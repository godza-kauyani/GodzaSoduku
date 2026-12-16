package com.example.engine

import androidx.annotation.StringRes
import com.example.R

enum class Difficulty(
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
    val targetClues: IntRange,
    val symmetricalRemovals: Boolean,
) {
    EASY(
        labelRes = R.string.difficulty_easy,
        subtitleRes = R.string.difficulty_easy_subtitle,
        targetClues = 39..43,
        symmetricalRemovals = true,
    ),
    MEDIUM(
        labelRes = R.string.difficulty_medium,
        subtitleRes = R.string.difficulty_medium_subtitle,
        targetClues = 32..36,
        symmetricalRemovals = true,
    ),
    HARD(
        labelRes = R.string.difficulty_hard,
        subtitleRes = R.string.difficulty_hard_subtitle,
        targetClues = 26..29,
        symmetricalRemovals = true,
    ),
    EXPERT(
        labelRes = R.string.difficulty_expert,
        subtitleRes = R.string.difficulty_expert_subtitle,
        targetClues = 22..25,
        symmetricalRemovals = false,
    );

    companion object {
        fun fromRaw(raw: String?): Difficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class HintTechnique {
    FIX_MISTAKE,
    NAKED_SINGLE,
    HIDDEN_SINGLE,
    NAKED_PAIR,
    SMART_REVEAL,
}

enum class HintUnitType {
    CELL,
    ROW,
    COLUMN,
    BOX,
}

data class SudokuHint(
    val technique: HintTechnique,
    val targetIndex: Int,
    val digit: Int,
    val unitType: HintUnitType,
    val relatedIndices: Set<Int>,
    val eliminateFromIndices: Set<Int> = emptySet(),
    val eliminateMask: Int = 0,
    val pairDigits: List<Int> = emptyList(),
)

data class GeneratedPuzzle(
    val difficulty: Difficulty,
    val puzzle: IntArray,
    val solution: IntArray,
    val clueCount: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GeneratedPuzzle) return false
        return difficulty == other.difficulty &&
            clueCount == other.clueCount &&
            puzzle.contentEquals(other.puzzle) &&
            solution.contentEquals(other.solution)
    }

    override fun hashCode(): Int {
        var result = difficulty.hashCode()
        result = 31 * result + puzzle.contentHashCode()
        result = 31 * result + solution.contentHashCode()
        result = 31 * result + clueCount
        return result
    }
}

data class MoveSnapshot(
    val board: IntArray,
    val notes: IntArray,
    val selectedIndex: Int?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MoveSnapshot) return false
        return selectedIndex == other.selectedIndex &&
            board.contentEquals(other.board) &&
            notes.contentEquals(other.notes)
    }

    override fun hashCode(): Int {
        var result = board.contentHashCode()
        result = 31 * result + notes.contentHashCode()
        result = 31 * result + (selectedIndex ?: -1)
        return result
    }
}

object SudokuCoords {
    const val GRID_SIZE = 9
    const val CELL_COUNT = 81
    const val ALL_DIGITS_MASK = 0b111_111_111

    fun rowOf(index: Int): Int = index / GRID_SIZE
    fun colOf(index: Int): Int = index % GRID_SIZE
    fun boxOf(index: Int): Int = (rowOf(index) / 3) * 3 + (colOf(index) / 3)
    fun boxOf(row: Int, col: Int): Int = (row / 3) * 3 + (col / 3)
    fun indexOf(row: Int, col: Int): Int = row * GRID_SIZE + col
    fun bitOf(digit: Int): Int = 1 shl (digit - 1)

    val rowIndices: Array<IntArray> = Array(GRID_SIZE) { r ->
        IntArray(GRID_SIZE) { c -> indexOf(r, c) }
    }

    val colIndices: Array<IntArray> = Array(GRID_SIZE) { c ->
        IntArray(GRID_SIZE) { r -> indexOf(r, c) }
    }

    val boxIndices: Array<IntArray> = Array(GRID_SIZE) { b ->
        val startRow = (b / 3) * 3
        val startCol = (b % 3) * 3
        IntArray(GRID_SIZE) { i -> indexOf(startRow + i / 3, startCol + i % 3) }
    }

    val peers: Array<IntArray> = Array(CELL_COUNT) { idx ->
        val r = rowOf(idx)
        val c = colOf(idx)
        val b = boxOf(r, c)
        val set = LinkedHashSet<Int>(20)
        for (i in rowIndices[r]) if (i != idx) set.add(i)
        for (i in colIndices[c]) if (i != idx) set.add(i)
        for (i in boxIndices[b]) if (i != idx) set.add(i)
        set.toIntArray()
    }

    fun coordLabel(index: Int): String = "R${rowOf(index) + 1}C${colOf(index) + 1}"

    fun maskToDigits(mask: Int): List<Int> {
        val result = ArrayList<Int>(9)
        for (d in 1..9) {
            if ((mask and bitOf(d)) != 0) result.add(d)
        }
        return result
    }

    fun boardToString(board: IntArray): String {
        val sb = StringBuilder(CELL_COUNT)
        for (i in 0 until CELL_COUNT) {
            sb.append(('0'.code + board[i].coerceIn(0, 9)).toChar())
        }
        return sb.toString()
    }

    fun stringToBoard(raw: String): IntArray? {
        if (raw.length != CELL_COUNT) return null
        val out = IntArray(CELL_COUNT)
        for (i in 0 until CELL_COUNT) {
            val ch = raw[i]
            if (ch !in '0'..'9') return null
            out[i] = ch - '0'
        }
        return out
    }

    fun formatDuration(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
