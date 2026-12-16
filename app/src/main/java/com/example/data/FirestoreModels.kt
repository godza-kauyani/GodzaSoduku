package com.example.data

import androidx.annotation.Keep
import com.example.engine.Difficulty
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ActiveGameStatus {
    IN_PROGRESS,
    COMPLETED,
    ABANDONED;

    companion object {
        fun fromRaw(raw: String?): ActiveGameStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IN_PROGRESS
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActiveGameDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val difficulty: String = Difficulty.MEDIUM.name,
    val puzzle: String = "",
    val solution: String = "",
    val board: String = "",
    val notes: List<Long> = emptyList(),
    val elapsedSeconds: Long = 0L,
    val mistakes: Long = 0L,
    val hintsUsed: Long = 0L,
    val status: String = ActiveGameStatus.IN_PROGRESS.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DifficultyStatsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val difficulty: String = Difficulty.MEDIUM.name,
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val totalWinSeconds: Long = 0L,
    val bestTimeSeconds: Long? = null,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val flawlessWins: Long = 0L,
    val totalHintsUsed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GameRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val difficulty: String = Difficulty.MEDIUM.name,
    val won: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val mistakes: Long = 0L,
    val hintsUsed: Long = 0L,
    @ServerTimestamp val completedAt: Timestamp? = null,
)

data class StatsSummary(
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val winRatePercent: Int = 0,
    val bestTimeSeconds: Long? = null,
    val averageTimeSeconds: Long? = null,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val flawlessWins: Long = 0L,
    val totalHintsUsed: Long = 0L,
)

data class CompletedGameOutcome(
    val isNewBest: Boolean,
    val currentStreak: Long,
    val bestTimeSeconds: Long?,
)
