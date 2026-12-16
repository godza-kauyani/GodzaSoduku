package com.example.data

import android.content.Context
import com.example.R
import com.example.engine.Difficulty
import com.example.engine.SudokuCoords
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SudokuRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun activeGameDoc(uid: String) = userDoc(uid).collection("activeGames").document(ACTIVE_GAME_ID)
    private fun statsCollection(uid: String) = userDoc(uid).collection("stats")
    private fun historyCollection(uid: String) = userDoc(uid).collection("gameHistory")

    fun observeActiveGame(userId: String): Flow<ActiveGameDoc?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val uid = requireUserId(userId)
        val path = "users/$uid/activeGames/$ACTIVE_GAME_ID"
        emitAll(
            activeGameDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) return@map null
                    val doc = snapshot.toObject(ActiveGameDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                    if (doc != null && ActiveGameStatus.fromRaw(doc.status) == ActiveGameStatus.IN_PROGRESS &&
                        doc.puzzle.length == SudokuCoords.CELL_COUNT &&
                        doc.solution.length == SudokuCoords.CELL_COUNT &&
                        doc.board.length == SudokuCoords.CELL_COUNT
                    ) {
                        doc
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStats(userId: String): Flow<List<DifficultyStatsDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val uid = requireUserId(userId)
        val path = "users/$uid/stats"
        emitAll(
            statsCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DifficultyStatsDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGameHistory(userId: String, limit: Long = 100L): Flow<List<GameRecordDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val uid = requireUserId(userId)
        val path = "users/$uid/gameHistory"
        emitAll(
            historyCollection(uid)
                .orderBy("completedAt", Query.Direction.DESCENDING)
                .limit(limit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameRecordDoc::class.java, ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, rawDisplayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val displayName = rawDisplayName
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.take(80)
                ?: "Player"
            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else if (snapshot.getString("displayName") != displayName) {
                docRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createActiveGame(
        userId: String,
        difficulty: Difficulty,
        puzzle: IntArray,
        solution: IntArray,
        board: IntArray,
        notes: IntArray,
    ): Result<Unit> {
        val path = "users/$userId/activeGames/$ACTIVE_GAME_ID"
        return try {
            val uid = requireUserId(userId)
            val docRef = activeGameDoc(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.delete().await()
            }
            val payload = mapOf(
                "userId" to uid,
                "difficulty" to difficulty.name,
                "puzzle" to SudokuCoords.boardToString(puzzle),
                "solution" to SudokuCoords.boardToString(solution),
                "board" to SudokuCoords.boardToString(board),
                "notes" to normalizeNotes(notes),
                "elapsedSeconds" to 0L,
                "mistakes" to 0L,
                "hintsUsed" to 0L,
                "status" to ActiveGameStatus.IN_PROGRESS.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveActiveGameProgress(
        userId: String,
        difficulty: Difficulty,
        puzzle: IntArray,
        solution: IntArray,
        board: IntArray,
        notes: IntArray,
        elapsedSeconds: Long,
        mistakes: Int,
        hintsUsed: Int,
    ): Result<Unit> {
        val path = "users/$userId/activeGames/$ACTIVE_GAME_ID"
        return try {
            val uid = requireUserId(userId)
            val docRef = activeGameDoc(uid)
            val clampedElapsed = elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS)
            val clampedMistakes = mistakes.coerceIn(0, MAX_MISTAKES).toLong()
            val clampedHints = hintsUsed.coerceIn(0, MAX_HINTS).toLong()
            val puzzleStr = SudokuCoords.boardToString(puzzle)
            val boardStr = SudokuCoords.boardToString(board)
            val solutionStr = SudokuCoords.boardToString(solution)
            val notesList = normalizeNotes(notes)

            val snapshot = docRef.get().await()
            if (snapshot.exists() &&
                snapshot.getString("status") == ActiveGameStatus.IN_PROGRESS.name &&
                snapshot.getString("puzzle") == puzzleStr &&
                snapshot.getString("difficulty") == difficulty.name
            ) {
                docRef.update(
                    mapOf(
                        "board" to boardStr,
                        "notes" to notesList,
                        "elapsedSeconds" to clampedElapsed,
                        "mistakes" to clampedMistakes,
                        "hintsUsed" to clampedHints,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                if (snapshot.exists()) {
                    docRef.delete().await()
                }
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "difficulty" to difficulty.name,
                        "puzzle" to puzzleStr,
                        "solution" to solutionStr,
                        "board" to boardStr,
                        "notes" to notesList,
                        "elapsedSeconds" to clampedElapsed,
                        "mistakes" to clampedMistakes,
                        "hintsUsed" to clampedHints,
                        "status" to ActiveGameStatus.IN_PROGRESS.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteActiveGame(userId: String): Result<Unit> {
        val path = "users/$userId/activeGames/$ACTIVE_GAME_ID"
        return try {
            val uid = requireUserId(userId)
            activeGameDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordFinishedGame(
        userId: String,
        difficulty: Difficulty,
        won: Boolean,
        elapsedSeconds: Long,
        mistakes: Int,
        hintsUsed: Int,
        clearActiveGame: Boolean = true,
    ): Result<CompletedGameOutcome> {
        val path = "users/$userId/stats/${difficulty.name}"
        return try {
            val uid = requireUserId(userId)
            val clampedElapsed = elapsedSeconds.coerceIn(0L, MAX_ELAPSED_SECONDS)
            val winTimeForBest = clampedElapsed.coerceAtLeast(1L)
            val clampedMistakes = mistakes.coerceIn(0, MAX_MISTAKES).toLong()
            val clampedHints = hintsUsed.coerceIn(0, MAX_HINTS).toLong()
            val flawless = won && clampedMistakes == 0L && clampedHints == 0L

            val statsRef = statsCollection(uid).document(difficulty.name)
            val historyRef = historyCollection(uid).document()
            val activeRef = activeGameDoc(uid)

            val outcome = db.runTransaction { transaction ->
                val statsSnap = transaction.get(statsRef)
                val prevPlayed = (statsSnap.getLong("gamesPlayed") ?: 0L).coerceAtLeast(0L)
                val prevWon = (statsSnap.getLong("gamesWon") ?: 0L).coerceAtLeast(0L)
                val prevTotalWinSec = (statsSnap.getLong("totalWinSeconds") ?: 0L).coerceAtLeast(0L)
                val prevBest = statsSnap.getLong("bestTimeSeconds")?.takeIf { it >= 1L }
                val prevCurrentStreak = (statsSnap.getLong("currentStreak") ?: 0L).coerceAtLeast(0L)
                val prevBestStreak = (statsSnap.getLong("bestStreak") ?: 0L).coerceAtLeast(0L)
                val prevFlawless = (statsSnap.getLong("flawlessWins") ?: 0L).coerceAtLeast(0L)
                val prevHints = (statsSnap.getLong("totalHintsUsed") ?: 0L).coerceAtLeast(0L)

                val newPlayed = (prevPlayed + 1L).coerceAtMost(MAX_COUNTER)
                val newWon = if (won) (prevWon + 1L).coerceAtMost(newPlayed) else prevWon.coerceAtMost(newPlayed)
                val newTotalWinSec = if (won) (prevTotalWinSec + winTimeForBest).coerceAtMost(MAX_TOTAL_SECONDS) else prevTotalWinSec
                val isNewBest = won && (prevBest == null || winTimeForBest < prevBest)
                val newBest: Long? = when {
                    !won -> prevBest
                    prevBest == null -> winTimeForBest
                    else -> minOf(prevBest, winTimeForBest)
                }
                val newCurrentStreak = if (won) (prevCurrentStreak + 1L).coerceAtMost(MAX_COUNTER) else 0L
                val newBestStreak = maxOf(prevBestStreak, newCurrentStreak).coerceAtMost(MAX_COUNTER)
                val newFlawless = if (flawless) (prevFlawless + 1L).coerceAtMost(newWon) else prevFlawless.coerceAtMost(newWon)
                val newHints = (prevHints + clampedHints).coerceAtMost(MAX_COUNTER)

                if (!statsSnap.exists()) {
                    val createMap = buildMap<String, Any> {
                        put("userId", uid)
                        put("difficulty", difficulty.name)
                        put("gamesPlayed", newPlayed)
                        put("gamesWon", newWon)
                        put("totalWinSeconds", newTotalWinSec)
                        if (newBest != null) put("bestTimeSeconds", newBest)
                        put("currentStreak", newCurrentStreak)
                        put("bestStreak", newBestStreak)
                        put("flawlessWins", newFlawless)
                        put("totalHintsUsed", newHints)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    transaction.set(statsRef, createMap)
                } else {
                    val updateMap = buildMap<String, Any> {
                        put("gamesPlayed", newPlayed)
                        put("gamesWon", newWon)
                        put("totalWinSeconds", newTotalWinSec)
                        if (newBest != null) put("bestTimeSeconds", newBest)
                        put("currentStreak", newCurrentStreak)
                        put("bestStreak", newBestStreak)
                        put("flawlessWins", newFlawless)
                        put("totalHintsUsed", newHints)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    transaction.update(statsRef, updateMap)
                }

                val recordMap = mapOf(
                    "userId" to uid,
                    "difficulty" to difficulty.name,
                    "won" to won,
                    "elapsedSeconds" to if (won) winTimeForBest else clampedElapsed,
                    "mistakes" to clampedMistakes,
                    "hintsUsed" to clampedHints,
                    "completedAt" to FieldValue.serverTimestamp(),
                )
                transaction.set(historyRef, recordMap)

                if (clearActiveGame) {
                    transaction.delete(activeRef)
                }

                CompletedGameOutcome(
                    isNewBest = isNewBest,
                    currentStreak = newCurrentStreak,
                    bestTimeSeconds = newBest,
                )
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAllStats(userId: String): Result<Unit> {
        val path = "users/$userId/stats"
        return try {
            val uid = requireUserId(userId)
            val statsSnap = statsCollection(uid).get().await()
            val historySnap = historyCollection(uid).get().await()
            val refs = statsSnap.documents.map { it.reference } + historySnap.documents.map { it.reference }
            for (chunk in refs.chunked(400)) {
                val batch = db.batch()
                for (ref in chunk) {
                    batch.delete(ref)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun normalizeNotes(notes: IntArray): List<Long> =
        List(SudokuCoords.CELL_COUNT) { idx ->
            (notes.getOrNull(idx) ?: 0).coerceIn(0, SudokuCoords.ALL_DIGITS_MASK).toLong()
        }

    companion object {
        const val ACTIVE_GAME_ID = "current"
        private const val MAX_ELAPSED_SECONDS = 359_999L
        private const val MAX_MISTAKES = 99
        private const val MAX_HINTS = 81
        private const val MAX_COUNTER = 1_000_000L
        private const val MAX_TOTAL_SECONDS = 999_999_999L
    }
}
