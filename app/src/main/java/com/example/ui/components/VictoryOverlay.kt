package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.SudokuCoords
import com.example.ui.theme.LocalSudokuColors
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.viewmodel.GameUiState
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val widthDp: Float,
    val heightDp: Float,
    val swayAmplitude: Float,
    val swayPhase: Float,
    val spinSpeed: Float,
    val colorSlot: Int,
    val isCircle: Boolean,
)

@Composable
fun VictoryOverlay(
    state: GameUiState,
    onPlayAgain: () -> Unit,
    onViewStats: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    var showCard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showCard = true
    }

    val pieces = remember {
        val rng = Random(2026)
        List(38) {
            ConfettiPiece(
                xFraction = rng.nextFloat(),
                startY = rng.nextFloat() * -1.2f,
                speed = 0.22f + rng.nextFloat() * 0.34f,
                widthDp = 6f + rng.nextFloat() * 6f,
                heightDp = 8f + rng.nextFloat() * 8f,
                swayAmplitude = 18f + rng.nextFloat() * 28f,
                swayPhase = rng.nextFloat() * 6.28f,
                spinSpeed = (if (rng.nextBoolean()) 1f else -1f) * (90f + rng.nextFloat() * 180f),
                colorSlot = rng.nextInt(4),
                isCircle = rng.nextFloat() < 0.28f,
            )
        }
    }
    val palette = listOf(cs.primary, boardColors.accentAmber, boardColors.success, cs.primaryContainer)
    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confettiTick",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (boardColors.isDark) 0.72f else 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (p in pieces) {
                val rawY = (p.startY + progress * p.speed * 3.2f) % 1.35f
                val y = (rawY - 0.12f) * size.height
                if (y < -40f || y > size.height + 40f) continue
                val x = p.xFraction * size.width +
                    sin((progress * 6.28f * 2f + p.swayPhase).toDouble()).toFloat() * p.swayAmplitude
                val color = palette[p.colorSlot].copy(alpha = 0.85f)
                val w = p.widthDp.dp.toPx()
                val h = p.heightDp.dp.toPx()
                rotate(degrees = progress * p.spinSpeed * 2f, pivot = Offset(x, y)) {
                    if (p.isCircle) {
                        drawCircle(color = color, radius = w * 0.55f, center = Offset(x, y))
                    } else {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(x - w / 2f, y - h / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showCard,
            enter = fadeIn(tween(260)) + scaleIn(
                initialScale = 0.86f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .widthIn(max = 420.dp)
                    .testTag("victory_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_victory_crest_1797423772941),
                        contentDescription = stringResource(R.string.victory_crest_cd),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(CircleShape)
                            .border(2.dp, cs.outlineVariant, CircleShape),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.victory_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(state.difficulty.labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant,
                    )

                    val isNewBest = state.victoryOutcome?.isNewBest == true
                    val isFlawless = state.mistakes == 0 && state.hintsUsed == 0
                    if (isNewBest || isFlawless) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isNewBest) {
                                VictoryBadge(
                                    icon = Icons.Rounded.EmojiEvents,
                                    label = stringResource(R.string.victory_new_best),
                                    containerColor = boardColors.accentAmberContainer,
                                    contentColor = boardColors.onAccentAmberContainer,
                                )
                            }
                            if (isFlawless) {
                                VictoryBadge(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = stringResource(R.string.victory_flawless),
                                    containerColor = boardColors.successContainer,
                                    contentColor = boardColors.onSuccessContainer,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VictoryStatBox(
                            label = stringResource(R.string.victory_stat_time),
                            value = SudokuCoords.formatDuration(state.elapsedSeconds.coerceAtLeast(1L)),
                            modifier = Modifier.weight(1f),
                        )
                        VictoryStatBox(
                            label = stringResource(R.string.victory_stat_mistakes),
                            value = state.mistakes.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VictoryStatBox(
                            label = stringResource(R.string.victory_stat_hints),
                            value = state.hintsUsed.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        VictoryStatBox(
                            label = stringResource(R.string.victory_stat_streak),
                            value = (state.victoryOutcome?.currentStreak ?: 1L).toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("victory_play_again_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.victory_play_again,
                                stringResource(state.difficulty.labelRes),
                            ),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onViewStats,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("victory_view_stats_button"),
                    ) {
                        Text(text = stringResource(R.string.victory_view_stats))
                    }
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = onBackHome,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("victory_back_home_button"),
                    ) {
                        Text(text = stringResource(R.string.victory_back_home))
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = contentColor,
            )
        }
    }
}

@Composable
private fun VictoryStatBox(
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
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = TabularNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = cs.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }
}
