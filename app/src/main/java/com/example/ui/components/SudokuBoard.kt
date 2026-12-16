package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserPreferences
import com.example.engine.SudokuCoords
import com.example.engine.SudokuCoords.GRID_SIZE
import com.example.engine.SudokuCoords.bitOf
import com.example.engine.SudokuCoords.boxOf
import com.example.engine.SudokuCoords.colOf
import com.example.engine.SudokuCoords.indexOf
import com.example.engine.SudokuCoords.rowOf
import com.example.ui.theme.LocalSudokuColors
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.viewmodel.GameUiState
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SudokuBoard(
    state: GameUiState,
    preferences: UserPreferences,
    onCellClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalSudokuColors.current
    val shape = RoundedCornerShape(16.dp)
    val selectedIndex = state.selectedIndex
    val selectedRow = selectedIndex?.let { rowOf(it) }
    val selectedCol = selectedIndex?.let { colOf(it) }
    val selectedBox = selectedIndex?.let { boxOf(it) }
    val selectedValue = when {
        state.lockedDigit != null -> state.lockedDigit
        selectedIndex != null -> state.board.getOrNull(selectedIndex)?.takeIf { it in 1..9 }
        else -> null
    }
    val activeHint = state.activeHint

    val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hintPulseAlpha",
    )

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("sudoku_board"),
        shape = shape,
        color = boardColors.boardSurface,
        tonalElevation = if (boardColors.isDark) 2.dp else 0.dp,
        shadowElevation = if (boardColors.isDark) 8.dp else 6.dp,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .border(width = 2.dp, color = boardColors.gridThick, shape = shape),
        ) {
            val cellSizeDp = maxWidth / GRID_SIZE
            val digitFontSize = (cellSizeDp.value * 0.56f).coerceIn(16f, 34f).sp
            val noteFontSize = (cellSizeDp.value * 0.23f).coerceIn(7.5f, 13f).sp

            Column(modifier = Modifier.fillMaxSize()) {
                for (row in 0 until GRID_SIZE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        for (col in 0 until GRID_SIZE) {
                            val idx = indexOf(row, col)
                            val value = state.board.getOrElse(idx) { 0 }
                            val isGiven = state.puzzle.getOrElse(idx) { 0 } != 0
                            val notesMask = state.notes.getOrElse(idx) { 0 }
                            val isSelected = idx == selectedIndex
                            val isPeer = preferences.highlightPeers && selectedIndex != null && !isSelected &&
                                (row == selectedRow || col == selectedCol || boxOf(row, col) == selectedBox)
                            val isSameDigit = preferences.highlightSameDigits && selectedValue != null &&
                                value == selectedValue && !isSelected
                            val isConflict = preferences.showConflicts && idx in state.conflicts
                            val isHintTarget = activeHint?.targetIndex == idx
                            val isHintRelated = activeHint != null && idx in activeHint.relatedIndices
                            val isHintEliminate = activeHint != null && idx in activeHint.eliminateFromIndices

                            SudokuCell(
                                index = idx,
                                row = row,
                                col = col,
                                value = value,
                                isGiven = isGiven,
                                notesMask = notesMask,
                                highlightedDigit = selectedValue.takeIf { preferences.highlightSameDigits },
                                isSelected = isSelected,
                                isPeer = isPeer,
                                isSameDigit = isSameDigit,
                                isConflict = isConflict,
                                isHintTarget = isHintTarget,
                                isHintRelated = isHintRelated,
                                isHintEliminate = isHintEliminate,
                                hintPulse = hintPulse,
                                isLastPlaced = state.lastPlacedIndex == idx,
                                lastPlacedSeq = state.lastPlacedSeq,
                                isShaking = state.shakeIndex == idx,
                                shakeSeq = state.shakeSeq,
                                isInWave = idx in state.completedWaveCells,
                                waveSeq = state.waveSeq,
                                waveOriginIndex = state.lastPlacedIndex ?: 40,
                                isHidden = state.isPaused,
                                digitFontSize = digitFontSize,
                                noteFontSize = noteFontSize,
                                onClick = { onCellClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            // Crisp interior thin & thick grid hairlines drawn over cell fills
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / GRID_SIZE
                val cellH = size.height / GRID_SIZE
                val thinStroke = 0.85.dp.toPx()
                val thickStroke = 1.9.dp.toPx()

                for (i in 1 until GRID_SIZE) {
                    val isBoxEdge = i % 3 == 0
                    val stroke = if (isBoxEdge) thickStroke else thinStroke
                    val color = if (isBoxEdge) boardColors.gridThick else boardColors.gridThin
                    val x = i * cellW
                    val y = i * cellH
                    drawLine(color = color, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = stroke)
                    drawLine(color = color, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = stroke)
                }

                // Crisp inset ring around the selected cell
                if (selectedIndex != null && !state.isPaused) {
                    val sr = rowOf(selectedIndex)
                    val sc = colOf(selectedIndex)
                    val inset = 1.5.dp.toPx()
                    drawRoundRect(
                        color = boardColors.userText.copy(alpha = 0.72f),
                        topLeft = Offset(sc * cellW + inset, sr * cellH + inset),
                        size = Size(cellW - inset * 2f, cellH - inset * 2f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun SudokuCell(
    index: Int,
    row: Int,
    col: Int,
    value: Int,
    isGiven: Boolean,
    notesMask: Int,
    highlightedDigit: Int?,
    isSelected: Boolean,
    isPeer: Boolean,
    isSameDigit: Boolean,
    isConflict: Boolean,
    isHintTarget: Boolean,
    isHintRelated: Boolean,
    isHintEliminate: Boolean,
    hintPulse: Float,
    isLastPlaced: Boolean,
    lastPlacedSeq: Int,
    isShaking: Boolean,
    shakeSeq: Int,
    isInWave: Boolean,
    waveSeq: Int,
    waveOriginIndex: Int,
    isHidden: Boolean,
    digitFontSize: TextUnit,
    noteFontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalSudokuColors.current
    val popScale = remember { Animatable(1f) }
    val shakeOffset = remember { Animatable(0f) }
    val waveScale = remember { Animatable(1f) }
    var waveFlash by remember { mutableStateOf(false) }

    LaunchedEffect(lastPlacedSeq) {
        if (lastPlacedSeq > 0 && isLastPlaced) {
            popScale.snapTo(0.62f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    LaunchedEffect(shakeSeq) {
        if (shakeSeq > 0 && isShaking) {
            for (target in floatArrayOf(8f, -8f, 6f, -6f, 3f, -3f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    LaunchedEffect(waveSeq) {
        if (waveSeq > 0 && isInWave) {
            val dist = abs(row - rowOf(waveOriginIndex)) + abs(col - colOf(waveOriginIndex))
            delay(dist * 34L)
            waveFlash = true
            waveScale.animateTo(1.1f, animationSpec = tween(durationMillis = 120))
            waveScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
            delay(180L)
            waveFlash = false
        }
    }

    val targetBg = when {
        isHidden -> boardColors.boardSurface
        waveFlash -> boardColors.cellCompletedWave
        isConflict && !isGiven -> boardColors.cellConflict
        isHintTarget -> boardColors.cellHintTarget.copy(alpha = hintPulse)
        isHintEliminate -> boardColors.cellHintEliminate
        isHintRelated -> boardColors.cellHintRelated
        isSelected -> boardColors.cellSelected
        isConflict && isGiven -> boardColors.cellConflict.copy(alpha = 0.72f)
        isSameDigit -> boardColors.cellSameDigit
        isPeer -> boardColors.cellPeer
        else -> boardColors.boardSurface
    }
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = if (waveFlash) 120 else 150),
        label = "cellBg",
    )

    val valueDesc = when {
        value == 0 -> stringResource(R.string.game_cell_empty)
        isGiven -> stringResource(R.string.game_cell_given, value)
        else -> stringResource(R.string.game_cell_value, value)
    }
    val cellDesc = stringResource(R.string.game_cell_cd, row + 1, col + 1, valueDesc)

    Box(
        modifier = modifier
            .background(bgColor)
            .semantics { contentDescription = cellDesc }
            .testTag("cell_$index")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!isHidden) {
            if (value in 1..9) {
                val textColor = when {
                    isConflict -> boardColors.conflictText
                    isHintTarget -> boardColors.hintText
                    isGiven -> boardColors.givenText
                    else -> boardColors.userText
                }
                val combinedScale = popScale.value * waveScale.value
                Text(
                    text = value.toString(),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = digitFontSize,
                    fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        .graphicsLayer {
                            scaleX = combinedScale
                            scaleY = combinedScale
                        },
                )
            } else if (notesMask != 0) {
                NotesMicroGrid(
                    notesMask = notesMask,
                    highlightedDigit = highlightedDigit,
                    fontSize = noteFontSize,
                    noteColor = boardColors.noteText,
                    highlightColor = boardColors.userText,
                )
            }
        }
    }
}

@Composable
private fun NotesMicroGrid(
    notesMask: Int,
    highlightedDigit: Int?,
    fontSize: TextUnit,
    noteColor: Color,
    highlightColor: Color,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.5.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        for (r in 0 until 3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (c in 0 until 3) {
                    val digit = r * 3 + c + 1
                    val present = (notesMask and bitOf(digit)) != 0
                    val isMatched = present && digit == highlightedDigit
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (present) {
                            Text(
                                text = digit.toString(),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = fontSize,
                                lineHeight = fontSize,
                                fontWeight = if (isMatched) FontWeight.Bold else FontWeight.Medium,
                                color = if (isMatched) highlightColor else noteColor,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniBoardPreview(
    puzzle: String,
    board: String,
    modifier: Modifier = Modifier,
) {
    val boardColors = LocalSudokuColors.current
    val desc = stringResource(R.string.hub_mini_board_cd)
    val shape = RoundedCornerShape(10.dp)

    Canvas(
        modifier = modifier
            .size(72.dp)
            .clip(shape)
            .background(boardColors.boardSurface)
            .border(1.2.dp, boardColors.gridThick.copy(alpha = 0.7f), shape)
            .semantics { contentDescription = desc },
    ) {
        val cell = size.width / GRID_SIZE
        val pad = cell * 0.22f
        val tileSize = cell - pad * 2f

        for (i in 0 until SudokuCoords.CELL_COUNT) {
            val r = rowOf(i)
            val c = colOf(i)
            val givenChar = puzzle.getOrNull(i) ?: '0'
            val curChar = board.getOrNull(i) ?: '0'
            when {
                givenChar in '1'..'9' -> {
                    drawRoundRect(
                        color = boardColors.givenText.copy(alpha = 0.72f),
                        topLeft = Offset(c * cell + pad, r * cell + pad),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                    )
                }
                curChar in '1'..'9' -> {
                    drawRoundRect(
                        color = boardColors.userText,
                        topLeft = Offset(c * cell + pad, r * cell + pad),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                    )
                }
            }
        }

        val thin = 0.45.dp.toPx()
        val thick = 1.1.dp.toPx()
        for (i in 1 until GRID_SIZE) {
            val isBox = i % 3 == 0
            val color = if (isBox) boardColors.gridThick.copy(alpha = 0.65f) else boardColors.gridThin.copy(alpha = 0.6f)
            val stroke = if (isBox) thick else thin
            val pos = i * cell
            drawLine(color, Offset(pos, 0f), Offset(pos, size.height), strokeWidth = stroke)
            drawLine(color, Offset(0f, pos), Offset(size.width, pos), strokeWidth = stroke)
        }
    }
}
