package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserPreferences
import com.example.engine.Difficulty
import com.example.engine.SudokuCoords
import com.example.ui.components.GameActionBar
import com.example.ui.components.HintBanner
import com.example.ui.components.NumberPad
import com.example.ui.components.SudokuBoard
import com.example.ui.components.VictoryOverlay
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.viewmodel.GameUiState

@Composable
fun GameScreen(
    state: GameUiState,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onCellClick: (Int) -> Unit,
    onDigitClick: (Int) -> Unit,
    onDigitLongClick: (Int) -> Unit,
    onUndo: () -> Unit,
    onErase: () -> Unit,
    onToggleNotes: () -> Unit,
    onRequestHint: () -> Unit,
    onApplyHint: () -> Unit,
    onDismissHint: () -> Unit,
    onAutoFillNotes: () -> Unit,
    onClearNotes: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onStartNewGame: (Difficulty) -> Unit,
    onContinueWithoutLimit: () -> Unit,
    onViewStatsFromVictory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }
    var showRestartDialog by remember { mutableStateOf(false) }
    var showNewPuzzleDialog by remember { mutableStateOf(false) }

    fun tickHaptic() {
        if (preferences.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun heavyHaptic() {
        if (preferences.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("game_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.game_back_cd),
                        tint = cs.onBackground,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = stringResource(state.difficulty.labelRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onBackground,
                    )
                    if (preferences.checkAgainstSolution) {
                        val showDots = preferences.mistakeLimitEnabled && !state.unlimitedMistakesForGame
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = if (showDots) {
                                    stringResource(R.string.game_mistakes_label, state.mistakes, state.maxMistakes)
                                } else {
                                    stringResource(R.string.game_mistakes_unlimited, state.mistakes)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.mistakes > 0) cs.error else cs.onSurfaceVariant,
                            )
                            if (showDots) {
                                for (i in 1..state.maxMistakes) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (i <= state.mistakes) cs.error else cs.outlineVariant
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                if (preferences.showTimer) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = cs.surfaceContainer,
                        modifier = Modifier.padding(end = 2.dp),
                    ) {
                        Text(
                            text = SudokuCoords.formatDuration(state.elapsedSeconds),
                            style = TabularNumberStyle.copy(fontSize = 14.sp),
                            color = cs.onSurface,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("game_timer_text"),
                        )
                    }
                }

                IconButton(
                    onClick = { if (state.isPaused) onResume() else onPause() },
                    enabled = !state.isGenerating && !state.isWon,
                    modifier = Modifier.testTag("game_pause_button"),
                ) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = stringResource(
                            if (state.isPaused) R.string.game_resume_cd else R.string.game_pause_cd
                        ),
                        tint = cs.onBackground,
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("game_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.game_more_cd),
                            tint = cs.onBackground,
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.game_menu_auto_notes)) },
                            leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onAutoFillNotes()
                            },
                            modifier = Modifier.testTag("menu_auto_notes"),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.game_menu_clear_notes)) },
                            leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onClearNotes()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.game_menu_restart)) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                showRestartDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.game_menu_new_puzzle)) },
                            leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                showNewPuzzleDialog = true
                            },
                        )
                    }
                }
            }

            if (state.isGenerating) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = cs.primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(38.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.hub_generating),
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    val isWide = maxWidth >= 680.dp || maxWidth > maxHeight + 110.dp

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center,
                            ) {
                                SudokuBoardWithPause(
                                    state = state,
                                    preferences = preferences,
                                    onCellClick = {
                                        tickHaptic()
                                        onCellClick(it)
                                    },
                                    onResume = onResume,
                                    onRestartClick = { showRestartDialog = true },
                                    modifier = Modifier.fillMaxHeight(0.94f),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(0.9f)
                                    .widthIn(max = 380.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AnimatedVisibility(
                                    visible = state.activeHint != null,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                ) {
                                    state.activeHint?.let { hint ->
                                        HintBanner(
                                            hint = hint,
                                            onApply = {
                                                tickHaptic()
                                                onApplyHint()
                                            },
                                            onDismiss = onDismissHint,
                                        )
                                    }
                                }
                                LockedDigitNotice(lockedDigit = state.lockedDigit)
                                GameActionBar(
                                    canUndo = state.canUndo,
                                    isNotesMode = state.isNotesMode,
                                    hintsUsed = state.hintsUsed,
                                    onUndo = { tickHaptic(); onUndo() },
                                    onErase = { tickHaptic(); onErase() },
                                    onToggleNotes = { tickHaptic(); onToggleNotes() },
                                    onHint = { tickHaptic(); onRequestHint() },
                                )
                                NumberPad(
                                    remainingCounts = state.digitRemainingCounts,
                                    lockedDigit = state.lockedDigit,
                                    isNotesMode = state.isNotesMode,
                                    hideCompletedDigits = preferences.hideCompletedDigits,
                                    compactThreeByThree = true,
                                    onDigitClick = { tickHaptic(); onDigitClick(it) },
                                    onDigitLongClick = { heavyHaptic(); onDigitLongClick(it) },
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Spacer(Modifier.height(4.dp))

                            SudokuBoardWithPause(
                                state = state,
                                preferences = preferences,
                                onCellClick = {
                                    tickHaptic()
                                    onCellClick(it)
                                },
                                onResume = onResume,
                                onRestartClick = { showRestartDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 500.dp),
                            )

                            Spacer(Modifier.height(12.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 500.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AnimatedVisibility(
                                    visible = state.activeHint != null,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                ) {
                                    state.activeHint?.let { hint ->
                                        HintBanner(
                                            hint = hint,
                                            onApply = {
                                                tickHaptic()
                                                onApplyHint()
                                            },
                                            onDismiss = onDismissHint,
                                        )
                                    }
                                }

                                LockedDigitNotice(lockedDigit = state.lockedDigit)

                                GameActionBar(
                                    canUndo = state.canUndo,
                                    isNotesMode = state.isNotesMode,
                                    hintsUsed = state.hintsUsed,
                                    onUndo = { tickHaptic(); onUndo() },
                                    onErase = { tickHaptic(); onErase() },
                                    onToggleNotes = { tickHaptic(); onToggleNotes() },
                                    onHint = { tickHaptic(); onRequestHint() },
                                )

                                NumberPad(
                                    remainingCounts = state.digitRemainingCounts,
                                    lockedDigit = state.lockedDigit,
                                    isNotesMode = state.isNotesMode,
                                    hideCompletedDigits = preferences.hideCompletedDigits,
                                    compactThreeByThree = false,
                                    onDigitClick = { tickHaptic(); onDigitClick(it) },
                                    onDigitLongClick = { heavyHaptic(); onDigitLongClick(it) },
                                )
                            }

                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }

        if (state.isWon) {
            VictoryOverlay(
                state = state,
                onPlayAgain = { onStartNewGame(state.difficulty) },
                onViewStats = onViewStatsFromVictory,
                onBackHome = onBack,
            )
        }
    }

    if (state.isMistakeLimitReached) {
        AlertDialog(
            onDismissRequest = { /* Require explicit choice */ },
            title = {
                Text(
                    text = stringResource(R.string.mistakes_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.mistakes_body, stringResource(state.difficulty.labelRes)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.canUndo) {
                        Button(
                            onClick = onUndo,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("mistakes_undo_button"),
                        ) {
                            Text(stringResource(R.string.mistakes_undo))
                        }
                    }
                    OutlinedButton(
                        onClick = onContinueWithoutLimit,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mistakes_continue_button"),
                    ) {
                        Text(stringResource(R.string.mistakes_continue))
                    }
                    TextButton(
                        onClick = { onStartNewGame(state.difficulty) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mistakes_new_game_button"),
                    ) {
                        Text(stringResource(R.string.mistakes_new_game))
                    }
                }
            },
        )
    }

    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text(stringResource(R.string.game_restart_title)) },
            text = { Text(stringResource(R.string.game_restart_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showRestartDialog = false
                        onRestart()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.game_restart_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestartDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (showNewPuzzleDialog) {
        AlertDialog(
            onDismissRequest = { showNewPuzzleDialog = false },
            title = { Text(stringResource(R.string.game_new_puzzle_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (diff in Difficulty.entries) {
                        Surface(
                            onClick = {
                                showNewPuzzleDialog = false
                                onStartNewGame(diff)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("dialog_diff_${diff.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(diff.labelRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "${diff.targetClues.first}–${diff.targetClues.last}",
                                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showNewPuzzleDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun SudokuBoardWithPause(
    state: GameUiState,
    preferences: UserPreferences,
    onCellClick: (Int) -> Unit,
    onResume: () -> Unit,
    onRestartClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val boardSide = if (maxHeight.value.isFinite() && maxHeight < maxWidth) maxHeight else maxWidth
        SudokuBoard(
            state = state,
            preferences = preferences,
            onCellClick = onCellClick,
            modifier = Modifier.size(boardSide),
        )
        androidx.compose.animation.AnimatedVisibility(
            visible = state.isPaused && !state.isWon,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, cs.outlineVariant),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 280.dp)
                    .testTag("game_paused_card"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.game_paused_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.game_paused_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("game_resume_overlay_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.game_paused_resume))
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = onRestartClick,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.game_paused_restart))
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedDigitNotice(lockedDigit: Int?) {
    val cs = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = lockedDigit != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val digit = lockedDigit ?: return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = cs.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = cs.onPrimaryContainer,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.game_locked_digit_hint, digit),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = cs.onPrimaryContainer,
                )
            }
        }
    }
}
