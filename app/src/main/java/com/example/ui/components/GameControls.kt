package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.HintTechnique
import com.example.engine.HintUnitType
import com.example.engine.SudokuCoords
import com.example.engine.SudokuHint
import com.example.ui.theme.LocalSudokuColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TabularNumberStyle

@Composable
fun GameActionBar(
    canUndo: Boolean,
    isNotesMode: Boolean,
    hintsUsed: Int,
    onUndo: () -> Unit,
    onErase: () -> Unit,
    onToggleNotes: () -> Unit,
    onHint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalSudokuColors.current
    val cs = MaterialTheme.colorScheme

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ActionTile(
            icon = Icons.AutoMirrored.Rounded.Undo,
            label = stringResource(R.string.game_action_undo),
            enabled = canUndo,
            containerColor = cs.surfaceContainer,
            contentColor = cs.onSurface,
            badgeText = null,
            onClick = onUndo,
            testTag = "action_undo_button",
            modifier = Modifier.weight(1f),
        )
        ActionTile(
            icon = Icons.Rounded.Backspace,
            label = stringResource(R.string.game_action_erase),
            enabled = true,
            containerColor = cs.surfaceContainer,
            contentColor = cs.onSurface,
            badgeText = null,
            onClick = onErase,
            testTag = "action_erase_button",
            modifier = Modifier.weight(1f),
        )
        ActionTile(
            icon = Icons.Rounded.Edit,
            label = stringResource(R.string.game_action_notes),
            enabled = true,
            containerColor = if (isNotesMode) cs.primary else cs.surfaceContainer,
            contentColor = if (isNotesMode) cs.onPrimary else cs.onSurface,
            badgeText = if (isNotesMode) stringResource(R.string.game_action_notes_on) else null,
            badgeColor = cs.onPrimary.copy(alpha = 0.2f),
            badgeTextColor = cs.onPrimary,
            onClick = onToggleNotes,
            testTag = "action_notes_button",
            modifier = Modifier.weight(1f),
        )
        ActionTile(
            icon = Icons.Rounded.Lightbulb,
            label = stringResource(R.string.game_action_hint),
            enabled = true,
            containerColor = boardColors.accentAmberContainer,
            contentColor = boardColors.onAccentAmberContainer,
            badgeText = if (hintsUsed > 0) hintsUsed.toString() else null,
            badgeColor = boardColors.accentAmber.copy(alpha = 0.18f),
            badgeTextColor = boardColors.onAccentAmberContainer,
            onClick = onHint,
            testTag = "action_hint_button",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    badgeColor: Color = Color.Transparent,
    badgeTextColor: Color = contentColor,
) {
    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(160),
        label = "actionBg",
    )
    val animatedFg by animateColorAsState(
        targetValue = if (enabled) contentColor else contentColor.copy(alpha = 0.38f),
        animationSpec = tween(160),
        label = "actionFg",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = animatedBg,
        contentColor = animatedFg,
        modifier = modifier
            .heightIn(min = 58.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(21.dp),
                    tint = animatedFg,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = animatedFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun NumberPad(
    remainingCounts: List<Int>,
    lockedDigit: Int?,
    isNotesMode: Boolean,
    hideCompletedDigits: Boolean,
    compactThreeByThree: Boolean,
    onDigitClick: (Int) -> Unit,
    onDigitLongClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (compactThreeByThree) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (col in 0 until 3) {
                        val digit = row * 3 + col + 1
                        NumberKey(
                            digit = digit,
                            remaining = remainingCounts.getOrElse(digit - 1) { 9 },
                            isLocked = lockedDigit == digit,
                            isNotesMode = isNotesMode,
                            dimWhenComplete = hideCompletedDigits,
                            onClick = { onDigitClick(digit) },
                            onLongClick = { onDigitLongClick(digit) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    } else {
        // 5 keys on top + 4 centered keys on bottom: every key stays >= 56dp x 58dp on all phones.
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (digit in 1..5) {
                    NumberKey(
                        digit = digit,
                        remaining = remainingCounts.getOrElse(digit - 1) { 9 },
                        isLocked = lockedDigit == digit,
                        isNotesMode = isNotesMode,
                        dimWhenComplete = hideCompletedDigits,
                        onClick = { onDigitClick(digit) },
                        onLongClick = { onDigitLongClick(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(0.82f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (digit in 6..9) {
                    NumberKey(
                        digit = digit,
                        remaining = remainingCounts.getOrElse(digit - 1) { 9 },
                        isLocked = lockedDigit == digit,
                        isNotesMode = isNotesMode,
                        dimWhenComplete = hideCompletedDigits,
                        onClick = { onDigitClick(digit) },
                        onLongClick = { onDigitLongClick(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NumberKey(
    digit: Int,
    remaining: Int,
    isLocked: Boolean,
    isNotesMode: Boolean,
    dimWhenComplete: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    val isComplete = remaining <= 0
    val keyAlpha by animateFloatAsState(
        targetValue = if (isComplete && dimWhenComplete && !isLocked) 0.42f else 1f,
        animationSpec = tween(200),
        label = "keyAlpha",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isLocked -> cs.primary
            isComplete && dimWhenComplete -> cs.surfaceContainerLow
            isNotesMode -> cs.surfaceContainerHigh
            else -> cs.surface
        },
        animationSpec = tween(150),
        label = "keyBg",
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            isLocked -> cs.onPrimary
            isComplete && dimWhenComplete -> cs.onSurfaceVariant
            isNotesMode -> cs.onSurface
            else -> cs.primary
        },
        animationSpec = tween(150),
        label = "keyFg",
    )
    val border = when {
        isLocked -> BorderStroke(1.5.dp, cs.primary)
        isNotesMode -> BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
        else -> BorderStroke(1.dp, cs.outlineVariant)
    }
    val shape = RoundedCornerShape(14.dp)
    val desc = if (isComplete) {
        stringResource(R.string.game_digit_done_cd, digit)
    } else {
        stringResource(R.string.game_digit_cd, digit, remaining)
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = border,
        shadowElevation = if (isLocked) 3.dp else if (boardColors.isDark || isComplete) 0.dp else 1.5.dp,
        modifier = modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 58.dp)
            .alpha(keyAlpha)
            .clip(shape)
            .semantics { contentDescription = desc }
            .testTag("numpad_$digit")
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = digit.toString(),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = if (isNotesMode) 20.sp else 24.sp,
                    fontWeight = if (isNotesMode) FontWeight.Medium else FontWeight.Bold,
                    color = fgColor,
                )
                if (isComplete) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = boardColors.success,
                        modifier = Modifier.size(12.dp),
                    )
                } else {
                    Text(
                        text = remaining.toString(),
                        style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        color = if (isLocked) cs.onPrimary.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                    )
                }
            }
            if (isLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = cs.onPrimary.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                        .size(11.dp),
                )
            }
        }
    }
}

@Composable
fun HintBanner(
    hint: SudokuHint,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalSudokuColors.current
    val coord = SudokuCoords.coordLabel(hint.targetIndex)
    val techniqueTitle = when (hint.technique) {
        HintTechnique.FIX_MISTAKE -> stringResource(R.string.hint_technique_fix)
        HintTechnique.NAKED_SINGLE -> stringResource(R.string.hint_technique_naked_single)
        HintTechnique.HIDDEN_SINGLE -> stringResource(R.string.hint_technique_hidden_single)
        HintTechnique.NAKED_PAIR -> stringResource(R.string.hint_technique_naked_pair)
        HintTechnique.SMART_REVEAL -> stringResource(R.string.hint_technique_smart_reveal)
    }
    val explanation = when (hint.technique) {
        HintTechnique.FIX_MISTAKE -> stringResource(R.string.hint_desc_fix, coord, hint.digit)
        HintTechnique.NAKED_SINGLE -> stringResource(R.string.hint_desc_naked_single, coord, hint.digit)
        HintTechnique.HIDDEN_SINGLE -> when (hint.unitType) {
            HintUnitType.ROW -> stringResource(
                R.string.hint_desc_hidden_single_row,
                coord,
                hint.digit,
                SudokuCoords.rowOf(hint.targetIndex) + 1,
            )
            HintUnitType.COLUMN -> stringResource(
                R.string.hint_desc_hidden_single_col,
                coord,
                hint.digit,
                SudokuCoords.colOf(hint.targetIndex) + 1,
            )
            else -> stringResource(
                R.string.hint_desc_hidden_single_box,
                coord,
                hint.digit,
                SudokuCoords.boxOf(hint.targetIndex) + 1,
            )
        }
        HintTechnique.NAKED_PAIR -> {
            val partner = hint.relatedIndices.firstOrNull()?.let { SudokuCoords.coordLabel(it) } ?: coord
            val d1 = hint.pairDigits.getOrElse(0) { 1 }
            val d2 = hint.pairDigits.getOrElse(1) { 2 }
            stringResource(R.string.hint_desc_naked_pair, coord, partner, d1, d2)
        }
        HintTechnique.SMART_REVEAL -> stringResource(R.string.hint_desc_smart_reveal, coord, hint.digit)
    }
    val applyLabel = when (hint.technique) {
        HintTechnique.FIX_MISTAKE -> stringResource(R.string.hint_apply_fix, hint.digit)
        HintTechnique.NAKED_PAIR -> stringResource(R.string.hint_apply_eliminate)
        else -> stringResource(R.string.hint_apply_digit, hint.digit)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = boardColors.accentAmberContainer,
        border = BorderStroke(1.dp, boardColors.accentAmber.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hint_banner"),
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, top = 8.dp, end = 6.dp, bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = boardColors.accentAmber,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = techniqueTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = boardColors.onAccentAmberContainer,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = boardColors.accentAmber,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hint_apply_button"),
                ) {
                    Text(
                        text = applyLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("hint_dismiss_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.hint_dismiss_cd),
                        tint = boardColors.onAccentAmberContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = boardColors.onAccentAmberContainer.copy(alpha = 0.9f),
                modifier = Modifier.padding(end = 10.dp),
            )
        }
    }
}
