package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveGameDoc
import com.example.data.CompletedGameOutcome
import com.example.data.DifficultyStatsDoc
import com.example.data.GameRecordDoc
import com.example.data.PreferencesRepository
import com.example.data.PreferencesRepository.BooleanPrefKey
import com.example.data.StatsSummary
import com.example.data.SudokuRepository
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.unwrapFirestoreError
import com.example.engine.Difficulty
import com.example.engine.HintTechnique
import com.example.engine.MoveSnapshot
import com.example.engine.SudokuCoords
import com.example.engine.SudokuCoords.CELL_COUNT
import com.example.engine.SudokuCoords.bitOf
import com.example.engine.SudokuCoords.peers
import com.example.engine.SudokuGenerator
import com.example.engine.SudokuHint
import com.example.engine.SudokuHintEngine
import com.example.engine.SudokuSolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    PLAY,
    STATS,
    SETTINGS,
}

sealed interface UiEvent {
    data object NoCellSelected : UiEvent
    data object NotesFilled : UiEvent
    data object NotesCleared : UiEvent
    data object NoHintAvailable : UiEvent
    data object StatsReset : UiEvent
    data class SyncError(val detail: String) : UiEvent
}

data class GameUiState(
    val isInGame: Boolean = false,
    val isGenerating: Boolean = false,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val puzzle: List<Int> = List(CELL_COUNT) { 0 },
    val solution: List<Int> = List(CELL_COUNT) { 0 },
    val board: List<Int> = List(CELL_COUNT) { 0 },
    val notes: List<Int> = List(CELL_COUNT) { 0 },
    val selectedIndex: Int? = null,
    val lockedDigit: Int? = null,
    val isNotesMode: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val mistakes: Int = 0,
    val maxMistakes: Int = MAX_MISTAKES_DEFAULT,
    val unlimitedMistakesForGame: Boolean = false,
    val hintsUsed: Int = 0,
    val activeHint: SudokuHint? = null,
    val conflicts: Set<Int> = emptySet(),
    val canUndo: Boolean = false,
    val isPaused: Boolean = false,
    val isWon: Boolean = false,
    val isMistakeLimitReached: Boolean = false,
    val victoryOutcome: CompletedGameOutcome? = null,
    val lastPlacedIndex: Int? = null,
    val lastPlacedSeq: Int = 0,
    val shakeIndex: Int? = null,
    val shakeSeq: Int = 0,
    val completedWaveCells: Set<Int> = emptySet(),
    val waveSeq: Int = 0,
    val digitRemainingCounts: List<Int> = List(9) { 9 },
) {
    val hasActiveBoard: Boolean
        get() = puzzle.size == CELL_COUNT && puzzle.any { it != 0 } && solution.any { it != 0 }

    val progressPercent: Int
        get() {
            if (!hasActiveBoard) return 0
            val totalEditable = puzzle.count { it == 0 }.coerceAtLeast(1)
            val filledEditable = (0 until CELL_COUNT).count { puzzle[it] == 0 && board[it] != 0 }
            return ((filledEditable * 100) / totalEditable).coerceIn(0, 100)
        }

    companion object {
        const val MAX_MISTAKES_DEFAULT = 3
    }
}

class SudokuViewModel(
    private val repository: SudokuRepository,
    private val preferencesRepository: PreferencesRepository,
    private val currentUserId: String,
    initialDisplayName: String?,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.PLAY)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedStatsDifficulty = MutableStateFlow<Difficulty?>(null)
    val selectedStatsDifficulty: StateFlow<Difficulty?> = _selectedStatsDifficulty.asStateFlow()

    private val _gameState = MutableStateFlow(GameUiState())
    val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _isForeground = MutableStateFlow(true)
    private val undoStack = ArrayDeque<MoveSnapshot>()
    private var saveJob: Job? = null
    private var hasUnsavedChanges = false
    private var currentPrefs = UserPreferences()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserPreferences(),
        )

    val savedGame: StateFlow<ActiveGameDoc?> = repository.observeActiveGame(currentUserId)
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing active game", fsError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    val statsState: StateFlow<UiState<List<DifficultyStatsDoc>>> = repository.observeStats(currentUserId)
        .map<List<DifficultyStatsDoc>, UiState<List<DifficultyStatsDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing stats", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load statistics"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val historyState: StateFlow<UiState<List<GameRecordDoc>>> = repository.observeGameHistory(currentUserId)
        .map<List<GameRecordDoc>, UiState<List<GameRecordDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing game history", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val checkChanged = prefs.checkAgainstSolution != currentPrefs.checkAgainstSolution ||
                    prefs.showConflicts != currentPrefs.showConflicts
                currentPrefs = prefs
                if (checkChanged) {
                    recomputeConflicts()
                }
            }
        }
        startTimerLoop()
    }

    private fun startTimerLoop() {
        viewModelScope.launch {
            combine(
                _gameState.map { state ->
                    state.isInGame &&
                        state.hasActiveBoard &&
                        !state.isGenerating &&
                        !state.isPaused &&
                        !state.isWon &&
                        !state.isMistakeLimitReached
                }.distinctUntilChanged(),
                _isForeground,
            ) { canTick, foreground -> canTick && foreground }
                .distinctUntilChanged()
                .collect { shouldRun ->
                    if (!shouldRun) return@collect
                    var ticksSinceSave = 0
                    while (isActive && _isForeground.value) {
                        delay(1000L)
                        val cur = _gameState.value
                        if (!cur.isInGame || cur.isPaused || cur.isWon || cur.isMistakeLimitReached || cur.isGenerating) {
                            break
                        }
                        _gameState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                        ticksSinceSave++
                        if (ticksSinceSave >= PERIODIC_SAVE_SECONDS) {
                            ticksSinceSave = 0
                            hasUnsavedChanges = true
                            flushProgressSave()
                        }
                    }
                }
        }
    }

    fun selectTab(tab: AppTab) {
        if (_gameState.value.isInGame) {
            exitGameToHub()
        }
        _selectedTab.value = tab
    }

    fun selectStatsDifficulty(difficulty: Difficulty?) {
        _selectedStatsDifficulty.value = difficulty
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        _isForeground.value = foreground
        if (!foreground && _gameState.value.isInGame) {
            val cur = _gameState.value
            if (cur.hasActiveBoard && !cur.isWon && !cur.isGenerating) {
                hasUnsavedChanges = true
                flushProgressSave()
            }
        }
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(currentPrefs.themeMode.next())
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun updatePreference(key: BooleanPrefKey, value: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateBoolean(key, value)
        }
    }

    fun resetStatistics() {
        viewModelScope.launch {
            val result = repository.resetAllStats(currentUserId)
            result.fold(
                onSuccess = { _events.tryEmit(UiEvent.StatsReset) },
                onFailure = { err ->
                    _events.tryEmit(UiEvent.SyncError(err.localizedMessage ?: "Reset failed"))
                },
            )
        }
    }

    fun startNewGame(difficulty: Difficulty, recordPreviousAsAbandoned: Boolean = false) {
        viewModelScope.launch {
            val previous = savedGame.value
            val current = _gameState.value
            val hadCurrentProgress = current.hasActiveBoard && !current.isWon &&
                (current.progressPercent > 0 || current.elapsedSeconds >= 30L)

            saveJob?.cancel()
            hasUnsavedChanges = false

            if (recordPreviousAsAbandoned) {
                if (hadCurrentProgress) {
                    repository.recordFinishedGame(
                        userId = currentUserId,
                        difficulty = current.difficulty,
                        won = false,
                        elapsedSeconds = current.elapsedSeconds,
                        mistakes = current.mistakes,
                        hintsUsed = current.hintsUsed,
                        clearActiveGame = true,
                    )
                } else if (previous != null) {
                    val prevPuzzle = SudokuCoords.stringToBoard(previous.puzzle)
                    val prevBoard = SudokuCoords.stringToBoard(previous.board)
                    val filled = if (prevPuzzle != null && prevBoard != null) {
                        (0 until CELL_COUNT).count { prevPuzzle[it] == 0 && prevBoard[it] != 0 }
                    } else 0
                    if (filled > 0 || previous.elapsedSeconds >= 30L) {
                        repository.recordFinishedGame(
                            userId = currentUserId,
                            difficulty = Difficulty.fromRaw(previous.difficulty),
                            won = false,
                            elapsedSeconds = previous.elapsedSeconds,
                            mistakes = previous.mistakes.toInt(),
                            hintsUsed = previous.hintsUsed.toInt(),
                            clearActiveGame = true,
                        )
                    }
                }
            }

            undoStack.clear()
            _gameState.value = GameUiState(
                isInGame = true,
                isGenerating = true,
                difficulty = difficulty,
            )

            val generated = withContext(Dispatchers.Default) {
                SudokuGenerator.generate(difficulty)
            }

            val puzzleList = generated.puzzle.toList()
            val solutionList = generated.solution.toList()
            val boardList = generated.puzzle.toList()
            val notesList = List(CELL_COUNT) { 0 }

            _gameState.value = GameUiState(
                isInGame = true,
                isGenerating = false,
                difficulty = difficulty,
                puzzle = puzzleList,
                solution = solutionList,
                board = boardList,
                notes = notesList,
                selectedIndex = null,
                lockedDigit = null,
                isNotesMode = false,
                elapsedSeconds = 0L,
                mistakes = 0,
                unlimitedMistakesForGame = !currentPrefs.mistakeLimitEnabled,
                hintsUsed = 0,
                activeHint = null,
                conflicts = emptySet(),
                canUndo = false,
                isPaused = false,
                isWon = false,
                isMistakeLimitReached = false,
                digitRemainingCounts = computeRemainingCounts(boardList),
            )

            val saveResult = repository.createActiveGame(
                userId = currentUserId,
                difficulty = difficulty,
                puzzle = generated.puzzle,
                solution = generated.solution,
                board = generated.puzzle,
                notes = IntArray(CELL_COUNT),
            )
            saveResult.onFailure { err ->
                _events.tryEmit(UiEvent.SyncError(err.localizedMessage ?: "Could not save game"))
            }
        }
    }

    fun resumeSavedGame() {
        val doc = savedGame.value ?: run {
            if (_gameState.value.hasActiveBoard && !_gameState.value.isWon) {
                _gameState.update { it.copy(isInGame = true, isPaused = false) }
            }
            return
        }
        val puzzleArr = SudokuCoords.stringToBoard(doc.puzzle) ?: return
        val solutionArr = SudokuCoords.stringToBoard(doc.solution) ?: return
        val boardArr = SudokuCoords.stringToBoard(doc.board) ?: return
        val notesArr = IntArray(CELL_COUNT) { idx ->
            (doc.notes.getOrNull(idx) ?: 0L).toInt().coerceIn(0, SudokuCoords.ALL_DIGITS_MASK)
        }
        val current = _gameState.value
        val samePuzzleAlreadyLoaded = current.hasActiveBoard &&
            !current.isWon &&
            SudokuCoords.boardToString(current.puzzle.toIntArray()) == doc.puzzle &&
            current.elapsedSeconds >= doc.elapsedSeconds

        if (samePuzzleAlreadyLoaded) {
            _gameState.update { it.copy(isInGame = true, isPaused = false) }
            return
        }

        undoStack.clear()
        val difficulty = Difficulty.fromRaw(doc.difficulty)
        val conflicts = if (currentPrefs.showConflicts) {
            SudokuSolver.findConflicts(boardArr, puzzleArr, solutionArr, currentPrefs.checkAgainstSolution)
        } else emptySet()
        val boardList = boardArr.toList()

        _gameState.value = GameUiState(
            isInGame = true,
            isGenerating = false,
            difficulty = difficulty,
            puzzle = puzzleArr.toList(),
            solution = solutionArr.toList(),
            board = boardList,
            notes = notesArr.toList(),
            elapsedSeconds = doc.elapsedSeconds.coerceAtLeast(0L),
            mistakes = doc.mistakes.toInt().coerceAtLeast(0),
            unlimitedMistakesForGame = !currentPrefs.mistakeLimitEnabled ||
                doc.mistakes >= GameUiState.MAX_MISTAKES_DEFAULT,
            hintsUsed = doc.hintsUsed.toInt().coerceAtLeast(0),
            conflicts = conflicts,
            canUndo = false,
            isPaused = false,
            isWon = false,
            isMistakeLimitReached = false,
            digitRemainingCounts = computeRemainingCounts(boardList),
        )
    }

    fun exitGameToHub() {
        val cur = _gameState.value
        if (cur.hasActiveBoard && !cur.isWon && !cur.isGenerating) {
            hasUnsavedChanges = true
            flushProgressSave()
        }
        _gameState.update { it.copy(isInGame = false, isPaused = false) }
    }

    fun pauseGame() {
        val cur = _gameState.value
        if (!cur.isInGame || cur.isWon || cur.isGenerating) return
        _gameState.update { it.copy(isPaused = true) }
        hasUnsavedChanges = true
        flushProgressSave()
    }

    fun resumeGame() {
        _gameState.update { it.copy(isPaused = false) }
    }

    fun selectCell(index: Int) {
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon || cur.isMistakeLimitReached) return
        if (index !in 0 until CELL_COUNT) return
        _gameState.update { it.copy(selectedIndex = index) }
        val locked = cur.lockedDigit
        if (locked != null && cur.puzzle[index] == 0) {
            inputDigit(locked, fromLockedTap = true)
        }
    }

    fun toggleLockedDigit(digit: Int) {
        val cur = _gameState.value
        if (digit !in 1..9 || !cur.hasActiveBoard || cur.isPaused || cur.isWon) return
        _gameState.update {
            val next = if (it.lockedDigit == digit) null else digit
            it.copy(lockedDigit = next)
        }
    }

    fun inputDigit(digit: Int, fromLockedTap: Boolean = false) {
        val cur = _gameState.value
        if (digit !in 1..9 || !cur.hasActiveBoard || cur.isPaused || cur.isWon || cur.isMistakeLimitReached) return
        val index = cur.selectedIndex
        if (index == null) {
            if (!fromLockedTap) {
                // Allow toggling locked digit or highlight cleanly by nudging the user
                _events.tryEmit(UiEvent.NoCellSelected)
            }
            return
        }
        if (cur.puzzle[index] != 0) return

        val boardArr = cur.board.toIntArray()
        val notesArr = cur.notes.toIntArray()
        val puzzleArr = cur.puzzle.toIntArray()
        val solutionArr = cur.solution.toIntArray()

        if (cur.isNotesMode) {
            if (boardArr[index] != 0) return
            pushUndo(cur)
            val bit = bitOf(digit)
            notesArr[index] = notesArr[index] xor bit
            val updatedHint = if (cur.activeHint?.targetIndex == index) null else cur.activeHint
            _gameState.update {
                it.copy(
                    notes = notesArr.toList(),
                    canUndo = undoStack.isNotEmpty(),
                    activeHint = updatedHint,
                )
            }
            scheduleProgressSave()
            return
        }

        // Normal digit entry
        if (boardArr[index] == digit) {
            if (!fromLockedTap) {
                eraseSelected()
            }
            return
        }

        pushUndo(cur)
        boardArr[index] = digit
        notesArr[index] = 0

        val isCorrect = digit == solutionArr[index]
        var newMistakes = cur.mistakes
        var triggeredShake = false
        if (!isCorrect && currentPrefs.checkAgainstSolution) {
            newMistakes = (cur.mistakes + 1).coerceAtMost(99)
            triggeredShake = true
        } else if (isCorrect && currentPrefs.autoRemoveNotes) {
            val bit = bitOf(digit)
            for (peer in peers[index]) {
                notesArr[peer] = notesArr[peer] and bit.inv()
            }
        }

        val conflicts = if (currentPrefs.showConflicts) {
            SudokuSolver.findConflicts(boardArr, puzzleArr, solutionArr, currentPrefs.checkAgainstSolution)
        } else emptySet()

        if (!currentPrefs.checkAgainstSolution && index in conflicts) {
            triggeredShake = true
        }

        val completedUnits = if (isCorrect) {
            SudokuSolver.completedUnitCells(boardArr, solutionArr, index)
        } else emptySet()

        val won = SudokuSolver.isSolved(boardArr)
        val boardList = boardArr.toList()
        val limitHit = !won &&
            currentPrefs.mistakeLimitEnabled &&
            !cur.unlimitedMistakesForGame &&
            newMistakes >= cur.maxMistakes

        val remaining = computeRemainingCounts(boardList)
        val nextLocked = if (cur.lockedDigit != null && remaining[cur.lockedDigit - 1] == 0) {
            null
        } else cur.lockedDigit

        _gameState.update { state ->
            state.copy(
                board = boardList,
                notes = notesArr.toList(),
                mistakes = newMistakes,
                conflicts = conflicts,
                canUndo = undoStack.isNotEmpty(),
                activeHint = if (state.activeHint?.targetIndex == index || won) null else state.activeHint,
                lockedDigit = nextLocked,
                lastPlacedIndex = if (!triggeredShake) index else state.lastPlacedIndex,
                lastPlacedSeq = if (!triggeredShake) state.lastPlacedSeq + 1 else state.lastPlacedSeq,
                shakeIndex = if (triggeredShake) index else state.shakeIndex,
                shakeSeq = if (triggeredShake) state.shakeSeq + 1 else state.shakeSeq,
                completedWaveCells = if (won) {
                    (0 until CELL_COUNT).toSet()
                } else if (completedUnits.isNotEmpty()) {
                    completedUnits
                } else {
                    state.completedWaveCells
                },
                waveSeq = if (won || completedUnits.isNotEmpty()) state.waveSeq + 1 else state.waveSeq,
                isWon = won,
                isMistakeLimitReached = limitHit,
                digitRemainingCounts = remaining,
            )
        }

        if (won) {
            handlePuzzleWon()
        } else {
            scheduleProgressSave()
        }
    }

    fun eraseSelected() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon || cur.isMistakeLimitReached) return
        val index = cur.selectedIndex ?: run {
            _events.tryEmit(UiEvent.NoCellSelected)
            return
        }
        if (cur.puzzle[index] != 0) return
        if (cur.board[index] == 0 && cur.notes[index] == 0) return

        pushUndo(cur)
        val boardArr = cur.board.toIntArray()
        val notesArr = cur.notes.toIntArray()
        boardArr[index] = 0
        notesArr[index] = 0
        val boardList = boardArr.toList()
        val conflicts = if (currentPrefs.showConflicts) {
            SudokuSolver.findConflicts(
                boardArr,
                cur.puzzle.toIntArray(),
                cur.solution.toIntArray(),
                currentPrefs.checkAgainstSolution,
            )
        } else emptySet()

        _gameState.update {
            it.copy(
                board = boardList,
                notes = notesArr.toList(),
                conflicts = conflicts,
                canUndo = undoStack.isNotEmpty(),
                activeHint = if (it.activeHint?.targetIndex == index) null else it.activeHint,
                digitRemainingCounts = computeRemainingCounts(boardList),
            )
        }
        scheduleProgressSave()
    }

    fun undo() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon) return
        val snapshot = undoStack.removeLastOrNull() ?: return
        val boardList = snapshot.board.toList()
        val conflicts = if (currentPrefs.showConflicts) {
            SudokuSolver.findConflicts(
                snapshot.board,
                cur.puzzle.toIntArray(),
                cur.solution.toIntArray(),
                currentPrefs.checkAgainstSolution,
            )
        } else emptySet()

        _gameState.update {
            it.copy(
                board = boardList,
                notes = snapshot.notes.toList(),
                selectedIndex = snapshot.selectedIndex ?: it.selectedIndex,
                conflicts = conflicts,
                canUndo = undoStack.isNotEmpty(),
                isMistakeLimitReached = false,
                activeHint = null,
                digitRemainingCounts = computeRemainingCounts(boardList),
            )
        }
        scheduleProgressSave()
    }

    fun toggleNotesMode() {
        _gameState.update { it.copy(isNotesMode = !it.isNotesMode) }
    }

    fun autoFillNotes() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon || cur.isMistakeLimitReached) return
        pushUndo(cur)
        val masks = SudokuSolver.allCandidateMasks(cur.board.toIntArray())
        _gameState.update {
            it.copy(
                notes = masks.toList(),
                canUndo = undoStack.isNotEmpty(),
            )
        }
        _events.tryEmit(UiEvent.NotesFilled)
        scheduleProgressSave()
    }

    fun clearAllNotes() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon) return
        if (cur.notes.all { it == 0 }) return
        pushUndo(cur)
        _gameState.update {
            it.copy(
                notes = List(CELL_COUNT) { 0 },
                canUndo = undoStack.isNotEmpty(),
            )
        }
        _events.tryEmit(UiEvent.NotesCleared)
        scheduleProgressSave()
    }

    fun requestHint() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon || cur.isMistakeLimitReached) return
        val hint = SudokuHintEngine.findHint(
            board = cur.board.toIntArray(),
            puzzle = cur.puzzle.toIntArray(),
            solution = cur.solution.toIntArray(),
            notes = cur.notes.toIntArray(),
            selectedIndex = cur.selectedIndex,
        )
        if (hint == null) {
            _events.tryEmit(UiEvent.NoHintAvailable)
            return
        }
        _gameState.update {
            it.copy(
                selectedIndex = hint.targetIndex,
                activeHint = hint,
            )
        }
    }

    fun applyActiveHint() {
        val cur = _gameState.value
        val hint = cur.activeHint ?: return
        if (!cur.hasActiveBoard || cur.isPaused || cur.isWon) return

        val boardArr = cur.board.toIntArray()
        val notesArr = cur.notes.toIntArray()
        val puzzleArr = cur.puzzle.toIntArray()
        val solutionArr = cur.solution.toIntArray()

        pushUndo(cur)

        if (hint.technique == HintTechnique.NAKED_PAIR) {
            for (idx in hint.eliminateFromIndices) {
                notesArr[idx] = notesArr[idx] and hint.eliminateMask.inv()
            }
            _gameState.update {
                it.copy(
                    notes = notesArr.toList(),
                    hintsUsed = (it.hintsUsed + 1).coerceAtMost(81),
                    activeHint = null,
                    canUndo = undoStack.isNotEmpty(),
                )
            }
            scheduleProgressSave()
            return
        }

        val target = hint.targetIndex
        if (puzzleArr[target] != 0) {
            _gameState.update { it.copy(activeHint = null) }
            return
        }

        boardArr[target] = hint.digit
        notesArr[target] = 0
        if (currentPrefs.autoRemoveNotes) {
            val bit = bitOf(hint.digit)
            for (peer in peers[target]) {
                notesArr[peer] = notesArr[peer] and bit.inv()
            }
        }

        val conflicts = if (currentPrefs.showConflicts) {
            SudokuSolver.findConflicts(boardArr, puzzleArr, solutionArr, currentPrefs.checkAgainstSolution)
        } else emptySet()
        val completedUnits = SudokuSolver.completedUnitCells(boardArr, solutionArr, target)
        val won = SudokuSolver.isSolved(boardArr)
        val boardList = boardArr.toList()

        _gameState.update { state ->
            state.copy(
                board = boardList,
                notes = notesArr.toList(),
                selectedIndex = target,
                hintsUsed = (state.hintsUsed + 1).coerceAtMost(81),
                conflicts = conflicts,
                activeHint = null,
                canUndo = undoStack.isNotEmpty(),
                lastPlacedIndex = target,
                lastPlacedSeq = state.lastPlacedSeq + 1,
                completedWaveCells = if (won) {
                    (0 until CELL_COUNT).toSet()
                } else if (completedUnits.isNotEmpty()) {
                    completedUnits
                } else {
                    state.completedWaveCells
                },
                waveSeq = if (won || completedUnits.isNotEmpty()) state.waveSeq + 1 else state.waveSeq,
                isWon = won,
                digitRemainingCounts = computeRemainingCounts(boardList),
            )
        }

        if (won) {
            handlePuzzleWon()
        } else {
            scheduleProgressSave()
        }
    }

    fun dismissHint() {
        _gameState.update { it.copy(activeHint = null) }
    }

    fun continueWithoutMistakeLimit() {
        _gameState.update {
            it.copy(
                unlimitedMistakesForGame = true,
                isMistakeLimitReached = false,
            )
        }
    }

    fun restartCurrentPuzzle() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard) return
        undoStack.clear()
        val puzzleList = cur.puzzle
        val notesList = List(CELL_COUNT) { 0 }
        _gameState.update {
            it.copy(
                board = puzzleList,
                notes = notesList,
                selectedIndex = null,
                lockedDigit = null,
                isNotesMode = false,
                elapsedSeconds = 0L,
                mistakes = 0,
                unlimitedMistakesForGame = !currentPrefs.mistakeLimitEnabled,
                hintsUsed = 0,
                activeHint = null,
                conflicts = emptySet(),
                canUndo = false,
                isPaused = false,
                isWon = false,
                isMistakeLimitReached = false,
                victoryOutcome = null,
                digitRemainingCounts = computeRemainingCounts(puzzleList),
            )
        }
        viewModelScope.launch {
            repository.createActiveGame(
                userId = currentUserId,
                difficulty = cur.difficulty,
                puzzle = cur.puzzle.toIntArray(),
                solution = cur.solution.toIntArray(),
                board = cur.puzzle.toIntArray(),
                notes = IntArray(CELL_COUNT),
            )
        }
    }

    fun openStatsFromVictory() {
        _gameState.update { it.copy(isInGame = false) }
        _selectedTab.value = AppTab.STATS
    }

    fun computeStatsSummary(
        stats: List<DifficultyStatsDoc>,
        history: List<GameRecordDoc>,
        filter: Difficulty?,
    ): StatsSummary {
        if (filter != null) {
            val doc = stats.firstOrNull { Difficulty.fromRaw(it.difficulty) == filter }
                ?: return StatsSummary()
            val winRate = if (doc.gamesPlayed > 0) {
                ((doc.gamesWon * 100.0) / doc.gamesPlayed).toInt().coerceIn(0, 100)
            } else 0
            val avg = if (doc.gamesWon > 0) doc.totalWinSeconds / doc.gamesWon else null
            return StatsSummary(
                gamesPlayed = doc.gamesPlayed,
                gamesWon = doc.gamesWon,
                winRatePercent = winRate,
                bestTimeSeconds = doc.bestTimeSeconds?.takeIf { it >= 1L },
                averageTimeSeconds = avg,
                currentStreak = doc.currentStreak,
                bestStreak = doc.bestStreak,
                flawlessWins = doc.flawlessWins,
                totalHintsUsed = doc.totalHintsUsed,
            )
        }

        if (stats.isEmpty()) return StatsSummary()
        val played = stats.sumOf { it.gamesPlayed }
        val won = stats.sumOf { it.gamesWon }
        val totalWinSec = stats.sumOf { it.totalWinSeconds }
        val bestTime = stats.mapNotNull { it.bestTimeSeconds?.takeIf { t -> t >= 1L } }.minOrNull()
        val flawless = stats.sumOf { it.flawlessWins }
        val hints = stats.sumOf { it.totalHintsUsed }
        val winRate = if (played > 0) ((won * 100.0) / played).toInt().coerceIn(0, 100) else 0
        val avg = if (won > 0) totalWinSec / won else null

        // Derive cross-difficulty streak from recent ordered history (or fall back to max tier streak).
        var currentStreak = 0L
        for (record in history) {
            if (record.won) currentStreak++ else break
        }
        var bestStreakFromHistory = 0L
        var running = 0L
        for (record in history.asReversed()) {
            if (record.won) {
                running++
                if (running > bestStreakFromHistory) bestStreakFromHistory = running
            } else {
                running = 0L
            }
        }
        val bestTierStreak = stats.maxOfOrNull { it.bestStreak } ?: 0L
        val bestStreak = maxOf(bestStreakFromHistory, bestTierStreak, currentStreak)

        return StatsSummary(
            gamesPlayed = played,
            gamesWon = won,
            winRatePercent = winRate,
            bestTimeSeconds = bestTime,
            averageTimeSeconds = avg,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            flawlessWins = flawless,
            totalHintsUsed = hints,
        )
    }

    private fun handlePuzzleWon() {
        saveJob?.cancel()
        hasUnsavedChanges = false
        val cur = _gameState.value
        viewModelScope.launch {
            val result = repository.recordFinishedGame(
                userId = currentUserId,
                difficulty = cur.difficulty,
                won = true,
                elapsedSeconds = cur.elapsedSeconds,
                mistakes = cur.mistakes,
                hintsUsed = cur.hintsUsed,
                clearActiveGame = true,
            )
            result.fold(
                onSuccess = { outcome ->
                    _gameState.update { it.copy(victoryOutcome = outcome) }
                },
                onFailure = { err ->
                    _events.tryEmit(UiEvent.SyncError(err.localizedMessage ?: "Could not save win"))
                },
            )
        }
    }

    private fun recomputeConflicts() {
        val cur = _gameState.value
        if (!cur.hasActiveBoard) return
        val conflicts = if (currentPrefs.showConflicts) {
            SudokuSolver.findConflicts(
                cur.board.toIntArray(),
                cur.puzzle.toIntArray(),
                cur.solution.toIntArray(),
                currentPrefs.checkAgainstSolution,
            )
        } else emptySet()
        _gameState.update { it.copy(conflicts = conflicts) }
    }

    private fun pushUndo(state: GameUiState) {
        if (undoStack.size >= MAX_UNDO_HISTORY) {
            undoStack.removeFirst()
        }
        undoStack.addLast(
            MoveSnapshot(
                board = state.board.toIntArray(),
                notes = state.notes.toIntArray(),
                selectedIndex = state.selectedIndex,
            )
        )
    }

    private fun scheduleProgressSave() {
        hasUnsavedChanges = true
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MS)
            flushProgressSave()
        }
    }

    private fun flushProgressSave() {
        if (!hasUnsavedChanges) return
        val cur = _gameState.value
        if (!cur.hasActiveBoard || cur.isWon || cur.isGenerating) {
            hasUnsavedChanges = false
            return
        }
        hasUnsavedChanges = false
        viewModelScope.launch {
            repository.saveActiveGameProgress(
                userId = currentUserId,
                difficulty = cur.difficulty,
                puzzle = cur.puzzle.toIntArray(),
                solution = cur.solution.toIntArray(),
                board = cur.board.toIntArray(),
                notes = cur.notes.toIntArray(),
                elapsedSeconds = cur.elapsedSeconds,
                mistakes = cur.mistakes,
                hintsUsed = cur.hintsUsed,
            )
        }
    }

    private fun computeRemainingCounts(board: List<Int>): List<Int> {
        val counts = IntArray(9) { 9 }
        for (v in board) {
            if (v in 1..9) counts[v - 1] = (counts[v - 1] - 1).coerceAtLeast(0)
        }
        return counts.toList()
    }

    private companion object {
        const val TAG = "SudokuVM"
        const val STOP_TIMEOUT_MS = 5_000L
        const val SAVE_DEBOUNCE_MS = 1_500L
        const val PERIODIC_SAVE_SECONDS = 15
        const val MAX_UNDO_HISTORY = 200
    }
}
