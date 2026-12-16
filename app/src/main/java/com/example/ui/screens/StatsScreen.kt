package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DifficultyStatsDoc
import com.example.data.GameRecordDoc
import com.example.data.StatsSummary
import com.example.data.UiState
import com.example.engine.Difficulty
import com.example.engine.SudokuCoords
import com.example.ui.theme.LocalSudokuColors
import com.example.ui.theme.TabularNumberStyle
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StatsScreen(
    statsState: UiState<List<DifficultyStatsDoc>>,
    historyState: UiState<List<GameRecordDoc>>,
    selectedDifficulty: Difficulty?,
    summary: StatsSummary,
    onSelectDifficulty: (Difficulty?) -> Unit,
    onStartPuzzleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current

    val allHistory = (historyState as? UiState.Success)?.data.orEmpty()
    val filteredHistory = remember(allHistory, selectedDifficulty) {
        if (selectedDifficulty == null) {
            allHistory
        } else {
            allHistory.filter { Difficulty.fromRaw(it.difficulty) == selectedDifficulty }
        }
    }
    val recentWins = remember(filteredHistory) {
        filteredHistory
            .filter { it.won && it.elapsedSeconds > 0L }
            .take(12)
            .asReversed()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = stringResource(R.string.stats_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = cs.onBackground,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.stats_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedDifficulty == null,
                        onClick = { onSelectDifficulty(null) },
                        label = { Text(stringResource(R.string.difficulty_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("stats_filter_all"),
                    )
                    for (diff in Difficulty.entries) {
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { onSelectDifficulty(diff) },
                            label = { Text(stringResource(diff.labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary,
                                selectedLabelColor = cs.onPrimary,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stats_filter_${diff.name.lowercase()}"),
                        )
                    }
                }
            }

            when {
                statsState is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = cs.primary)
                        }
                    }
                }
                statsState is UiState.Error -> {
                    item(key = "error") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cs.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(34.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.stats_error_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onErrorContainer,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = statsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onErrorContainer.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                summary.gamesPlayed == 0L -> {
                    item(key = "empty") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 34.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_victory_crest_1797423772941),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(CircleShape)
                                        .alpha(0.75f),
                                )
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.stats_empty_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = cs.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.stats_empty_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(20.dp))
                                Button(
                                    onClick = onStartPuzzleClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("stats_empty_cta_button"),
                                ) {
                                    Text(stringResource(R.string.stats_empty_cta))
                                }
                            }
                        }
                    }
                }
                else -> {
                    item(key = "kpi_row_1") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KpiCard(
                                icon = Icons.Rounded.EmojiEvents,
                                iconBg = cs.primaryContainer,
                                iconTint = cs.primary,
                                label = stringResource(R.string.stats_kpi_won),
                                value = summary.gamesWon.toString(),
                                subtitle = stringResource(R.string.stats_kpi_played_sub, summary.gamesPlayed),
                                modifier = Modifier.weight(1f),
                            )
                            WinRateKpiCard(
                                winRatePercent = summary.winRatePercent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "kpi_row_2") {
                        val placeholder = stringResource(R.string.stats_kpi_placeholder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KpiCard(
                                icon = Icons.Rounded.Bolt,
                                iconBg = boardColors.accentAmberContainer,
                                iconTint = boardColors.accentAmber,
                                label = stringResource(R.string.stats_kpi_best_time),
                                value = summary.bestTimeSeconds?.let { SudokuCoords.formatDuration(it) } ?: placeholder,
                                subtitle = null,
                                modifier = Modifier.weight(1f),
                            )
                            KpiCard(
                                icon = Icons.Rounded.Schedule,
                                iconBg = boardColors.successContainer,
                                iconTint = boardColors.success,
                                label = stringResource(R.string.stats_kpi_avg_time),
                                value = summary.averageTimeSeconds?.let { SudokuCoords.formatDuration(it) } ?: placeholder,
                                subtitle = null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "streaks") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.stats_streaks_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.onSurface,
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    MiniMetricTile(
                                        icon = Icons.Rounded.LocalFireDepartment,
                                        tint = boardColors.accentAmber,
                                        label = stringResource(R.string.stats_current_streak),
                                        value = summary.currentStreak.toString(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    MiniMetricTile(
                                        icon = Icons.Rounded.EmojiEvents,
                                        tint = cs.primary,
                                        label = stringResource(R.string.stats_best_streak),
                                        value = summary.bestStreak.toString(),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    MiniMetricTile(
                                        icon = Icons.Rounded.AutoAwesome,
                                        tint = boardColors.success,
                                        label = stringResource(R.string.stats_flawless_wins),
                                        value = summary.flawlessWins.toString(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    MiniMetricTile(
                                        icon = Icons.Rounded.Lightbulb,
                                        tint = cs.onSurfaceVariant,
                                        label = stringResource(R.string.stats_hints_used),
                                        value = summary.totalHintsUsed.toString(),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    if (recentWins.isNotEmpty()) {
                        item(key = "trend") {
                            SolveTimeTrendCard(
                                wins = recentWins,
                                averageSeconds = summary.averageTimeSeconds,
                            )
                        }
                    }

                    if (filteredHistory.isNotEmpty()) {
                        item(key = "recent_heading") {
                            Text(
                                text = stringResource(R.string.stats_recent_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        items(filteredHistory.take(25), key = { it.id.ifBlank { it.hashCode().toString() } }) { record ->
                            RecentGameRow(record = record)
                        }
                    }
                }
            }

            item(key = "bottom_pad") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconBg,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                style = TabularNumberStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = cs.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun WinRateKpiCard(
    winRatePercent: Int,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    val animatedSweep = remember { Animatable(0f) }
    LaunchedEffect(winRatePercent) {
        animatedSweep.animateTo(
            targetValue = (winRatePercent.coerceIn(0, 100) / 100f) * 360f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    drawCircle(
                        color = boardColors.successContainer,
                        style = Stroke(width = stroke),
                    )
                    drawArc(
                        color = boardColors.success,
                        startAngle = -90f,
                        sweepAngle = animatedSweep.value,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "$winRatePercent%",
                style = TabularNumberStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = cs.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.stats_kpi_win_rate),
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniMetricTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerLow,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = value,
                    style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SolveTimeTrendCard(
    wins: List<GameRecordDoc>,
    averageSeconds: Long?,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    val maxTime = wins.maxOf { it.elapsedSeconds }.coerceAtLeast(1L)
    val minTime = wins.minOf { it.elapsedSeconds }
    val avg = averageSeconds ?: (wins.sumOf { it.elapsedSeconds } / wins.size)
    val grow = remember { Animatable(0f) }

    LaunchedEffect(wins) {
        grow.snapTo(0f)
        grow.animateTo(1f, animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }

    val chartDesc = stringResource(R.string.stats_trend_cd)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.stats_trend_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.stats_trend_subtitle,
                            wins.size,
                            SudokuCoords.formatDuration(avg),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Text(
                    text = SudokuCoords.formatDuration(minTime),
                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                    color = boardColors.success,
                )
            }

            Spacer(Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .semantics { contentDescription = chartDesc }
                    .testTag("stats_trend_chart"),
            ) {
                val count = wins.size
                val gap = 8.dp.toPx()
                val slotWidth = (size.width - gap * (count - 1).coerceAtLeast(0)) / count.coerceAtLeast(1)
                val barWidth = slotWidth.coerceIn(10.dp.toPx(), 30.dp.toPx())
                val totalBarsWidth = barWidth * count + gap * (count - 1).coerceAtLeast(0)
                val startX = (size.width - totalBarsWidth) / 2f

                // Dashed average reference line
                val avgRatio = (avg.toFloat() / maxTime.toFloat()).coerceIn(0.08f, 0.96f)
                val avgY = size.height * (1f - avgRatio)
                drawLine(
                    color = boardColors.accentAmber.copy(alpha = 0.65f),
                    start = Offset(0f, avgY),
                    end = Offset(size.width, avgY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                // Baseline
                drawLine(
                    color = cs.outlineVariant,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                )

                wins.forEachIndexed { index, record ->
                    val ratio = (record.elapsedSeconds.toFloat() / maxTime.toFloat()).coerceIn(0.12f, 1f)
                    val barHeight = (size.height - 6.dp.toPx()) * ratio * grow.value
                    val left = startX + index * (barWidth + gap)
                    val top = size.height - barHeight
                    val isBest = record.elapsedSeconds == minTime
                    drawRoundRect(
                        color = if (isBest) boardColors.success else cs.primary.copy(alpha = 0.78f),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentGameRow(record: GameRecordDoc) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    val difficulty = Difficulty.fromRaw(record.difficulty)
    val todayLabel = stringResource(R.string.common_date_today)
    val yesterdayLabel = stringResource(R.string.common_date_yesterday)
    val dateLabel = remember(record.completedAt, todayLabel, yesterdayLabel) {
        formatRecordDate(record.completedAt, todayLabel, yesterdayLabel)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (record.won) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                contentDescription = stringResource(
                    if (record.won) R.string.stats_outcome_won else R.string.stats_outcome_ended
                ),
                tint = if (record.won) boardColors.success else cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(difficulty.labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (record.won) boardColors.successContainer else cs.surfaceContainer,
                    ) {
                        Text(
                            text = stringResource(
                                if (record.won) R.string.stats_outcome_won else R.string.stats_outcome_ended
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (record.won) boardColors.onSuccessContainer else cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.stats_record_meta, record.mistakes, record.hintsUsed),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = SudokuCoords.formatDuration(record.elapsedSeconds),
                    style = TabularNumberStyle.copy(fontSize = 14.sp),
                    color = cs.onSurface,
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatRecordDate(
    timestamp: Timestamp?,
    todayLabel: String,
    yesterdayLabel: String,
): String {
    val date = timestamp?.toDate() ?: Date()
    val cal = Calendar.getInstance().apply { time = date }
    val now = Calendar.getInstance()
    return when {
        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) -> todayLabel
        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) - 1 -> yesterdayLabel
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
    }
}
