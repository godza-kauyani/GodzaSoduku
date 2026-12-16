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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveGameDoc
import com.example.data.DifficultyStatsDoc
import com.example.data.StatsSummary
import com.example.data.ThemeMode
import com.example.engine.Difficulty
import com.example.engine.SudokuCoords
import com.example.ui.components.MiniBoardPreview
import com.example.ui.theme.LocalSudokuColors
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.viewmodel.GameUiState

@Composable
fun PlayHubScreen(
    firstName: String?,
    themeMode: ThemeMode,
    savedGame: ActiveGameDoc?,
    localGame: GameUiState,
    statsByDifficulty: Map<Difficulty, DifficultyStatsDoc>,
    overallSummary: StatsSummary,
    onCycleTheme: () -> Unit,
    onResumeGame: () -> Unit,
    onStartNewGame: (Difficulty, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    var pendingDifficulty by remember { mutableStateOf<Difficulty?>(null) }

    val resumeInfo = remember(savedGame, localGame) {
        when {
            localGame.hasActiveBoard && !localGame.isWon -> ResumePreview(
                difficulty = localGame.difficulty,
                puzzle = SudokuCoords.boardToString(localGame.puzzle.toIntArray()),
                board = SudokuCoords.boardToString(localGame.board.toIntArray()),
                progressPercent = localGame.progressPercent,
                elapsedSeconds = localGame.elapsedSeconds,
                mistakes = localGame.mistakes,
            )
            savedGame != null -> {
                val p = SudokuCoords.stringToBoard(savedGame.puzzle)
                val b = SudokuCoords.stringToBoard(savedGame.board)
                val progress = if (p != null && b != null) {
                    val editable = p.count { it == 0 }.coerceAtLeast(1)
                    val filled = (0 until SudokuCoords.CELL_COUNT).count { p[it] == 0 && b[it] != 0 }
                    ((filled * 100) / editable).coerceIn(0, 100)
                } else 0
                ResumePreview(
                    difficulty = Difficulty.fromRaw(savedGame.difficulty),
                    puzzle = savedGame.puzzle,
                    board = savedGame.board,
                    progressPercent = progress,
                    elapsedSeconds = savedGame.elapsedSeconds,
                    mistakes = savedGame.mistakes.toInt(),
                )
            }
            else -> null
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!firstName.isNullOrBlank()) {
                                stringResource(R.string.hub_greeting_named, firstName)
                            } else {
                                stringResource(R.string.hub_greeting_default)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = cs.onBackground,
                        )
                    }
                    IconButton(
                        onClick = onCycleTheme,
                        modifier = Modifier.testTag("hub_theme_toggle_button"),
                    ) {
                        Icon(
                            imageVector = when (themeMode) {
                                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                            },
                            contentDescription = stringResource(R.string.hub_quick_theme_cd),
                            tint = cs.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            if (overallSummary.gamesWon > 0 || overallSummary.currentStreak > 0) {
                item(key = "badges") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SummaryChip(
                            icon = Icons.Rounded.LocalFireDepartment,
                            text = stringResource(R.string.hub_streak_badge, overallSummary.currentStreak),
                            containerColor = boardColors.accentAmberContainer,
                            contentColor = boardColors.onAccentAmberContainer,
                        )
                        SummaryChip(
                            icon = Icons.Rounded.EmojiEvents,
                            text = stringResource(R.string.hub_solved_badge, overallSummary.gamesWon),
                            containerColor = boardColors.successContainer,
                            contentColor = boardColors.onSuccessContainer,
                        )
                    }
                }
            }

            item(key = "continue") {
                AnimatedVisibility(
                    visible = resumeInfo != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val info = resumeInfo ?: return@AnimatedVisibility
                    Surface(
                        onClick = onResumeGame,
                        shape = RoundedCornerShape(22.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_continue_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MiniBoardPreview(
                                puzzle = info.puzzle,
                                board = info.board,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.hub_continue_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onPrimaryContainer,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = cs.primary.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = stringResource(info.difficulty.labelRes),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        R.string.hub_continue_progress,
                                        info.progressPercent,
                                        SudokuCoords.formatDuration(info.elapsedSeconds),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { info.progressPercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = cs.primary,
                                    trackColor = cs.primary.copy(alpha = 0.18f),
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Surface(
                                shape = CircleShape,
                                color = cs.primary,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.hub_continue_button),
                                        tint = cs.onPrimary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "section_heading") {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = stringResource(R.string.hub_new_game_heading),
                        style = MaterialTheme.typography.headlineSmall,
                        color = cs.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.hub_new_game_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            items(Difficulty.entries, key = { it.name }) { difficulty ->
                val tierStats = statsByDifficulty[difficulty]
                DifficultyCard(
                    difficulty = difficulty,
                    bestTimeSeconds = tierStats?.bestTimeSeconds?.takeIf { it >= 1L },
                    onClick = {
                        val hasProgress = resumeInfo != null &&
                            (resumeInfo.progressPercent > 0 || resumeInfo.elapsedSeconds >= 30L)
                        if (hasProgress) {
                            pendingDifficulty = difficulty
                        } else {
                            onStartNewGame(difficulty, false)
                        }
                    },
                )
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    val chosen = pendingDifficulty
    if (chosen != null && resumeInfo != null) {
        AlertDialog(
            onDismissRequest = { pendingDifficulty = null },
            title = {
                Text(
                    text = stringResource(R.string.hub_replace_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.hub_replace_body,
                        stringResource(resumeInfo.difficulty.labelRes),
                        resumeInfo.progressPercent,
                        stringResource(chosen.labelRes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDifficulty = null
                        onStartNewGame(chosen, true)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("replace_game_confirm_button"),
                ) {
                    Text(stringResource(R.string.hub_replace_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDifficulty = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.hub_replace_cancel))
                }
            },
        )
    }
}

private data class ResumePreview(
    val difficulty: Difficulty,
    val puzzle: String,
    val board: String,
    val progressPercent: Int,
    val elapsedSeconds: Long,
    val mistakes: Int,
)

@Composable
private fun SummaryChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
            )
        }
    }
}

@Composable
private fun DifficultyCard(
    difficulty: Difficulty,
    bestTimeSeconds: Long?,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    val (level, accentColor, accentBg) = when (difficulty) {
        Difficulty.EASY -> Triple(1, boardColors.success, boardColors.successContainer)
        Difficulty.MEDIUM -> Triple(2, cs.primary, cs.primaryContainer)
        Difficulty.HARD -> Triple(3, boardColors.accentAmber, boardColors.accentAmberContainer)
        Difficulty.EXPERT -> Triple(4, cs.error, cs.errorContainer)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        shadowElevation = if (boardColors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("difficulty_card_${difficulty.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentBg,
                modifier = Modifier.size(46.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    for (bar in 1..4) {
                        val active = bar <= level
                        Box(
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .width(4.dp)
                                .height((7 + bar * 3.5f).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (active) accentColor else accentColor.copy(alpha = 0.22f)
                                ),
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(difficulty.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(difficulty.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (bestTimeSeconds != null) {
                        stringResource(R.string.difficulty_best_label, SudokuCoords.formatDuration(bestTimeSeconds))
                    } else {
                        stringResource(R.string.difficulty_no_best)
                    },
                    style = if (bestTimeSeconds != null) {
                        TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = if (bestTimeSeconds != null) cs.onSurface else cs.onSurfaceVariant,
                )
            }

            Spacer(Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = cs.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
