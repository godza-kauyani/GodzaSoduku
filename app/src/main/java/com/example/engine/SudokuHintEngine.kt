package com.example.engine

import com.example.engine.SudokuCoords.CELL_COUNT
import com.example.engine.SudokuCoords.GRID_SIZE
import com.example.engine.SudokuCoords.bitOf
import com.example.engine.SudokuCoords.boxIndices
import com.example.engine.SudokuCoords.boxOf
import com.example.engine.SudokuCoords.colIndices
import com.example.engine.SudokuCoords.colOf
import com.example.engine.SudokuCoords.maskToDigits
import com.example.engine.SudokuCoords.rowIndices
import com.example.engine.SudokuCoords.rowOf

object SudokuHintEngine {

    fun findHint(
        board: IntArray,
        puzzle: IntArray,
        solution: IntArray,
        notes: IntArray,
        selectedIndex: Int?,
    ): SudokuHint? {
        // 1. Flag incorrect user entries first so hints never build on a wrong move.
        val wrongIndices = (0 until CELL_COUNT).filter {
            board[it] != 0 && puzzle[it] == 0 && board[it] != solution[it]
        }
        if (wrongIndices.isNotEmpty()) {
            val target = if (selectedIndex != null && selectedIndex in wrongIndices) {
                selectedIndex
            } else {
                wrongIndices.first()
            }
            return SudokuHint(
                technique = HintTechnique.FIX_MISTAKE,
                targetIndex = target,
                digit = solution[target],
                unitType = HintUnitType.CELL,
                relatedIndices = wrongIndices.toSet() - target,
            )
        }

        val candidateMasks = SudokuSolver.allCandidateMasks(board)

        // 2. Naked Single (prefer selected cell if it is a naked single).
        val orderedEmpties = buildList {
            if (selectedIndex != null && board[selectedIndex] == 0) add(selectedIndex)
            for (i in 0 until CELL_COUNT) {
                if (i != selectedIndex && board[i] == 0) add(i)
            }
        }
        for (idx in orderedEmpties) {
            val mask = candidateMasks[idx]
            if (Integer.bitCount(mask) == 1) {
                val digit = Integer.numberOfTrailingZeros(mask) + 1
                val related = (rowIndices[rowOf(idx)].asSequence() +
                    colIndices[colOf(idx)].asSequence() +
                    boxIndices[boxOf(idx)].asSequence())
                    .filter { it != idx && board[it] != 0 }
                    .toSet()
                return SudokuHint(
                    technique = HintTechnique.NAKED_SINGLE,
                    targetIndex = idx,
                    digit = digit,
                    unitType = HintUnitType.CELL,
                    relatedIndices = related,
                )
            }
        }

        // 3. Hidden Single across rows, columns, and 3x3 boxes.
        findHiddenSingle(board, candidateMasks, rowIndices, HintUnitType.ROW)?.let { return it }
        findHiddenSingle(board, candidateMasks, colIndices, HintUnitType.COLUMN)?.let { return it }
        findHiddenSingle(board, candidateMasks, boxIndices, HintUnitType.BOX)?.let { return it }

        // 4. Naked Pair note elimination (only when the player has pencil notes to trim).
        findNakedPair(board, candidateMasks, notes)?.let { return it }

        // 5. Smart Reveal fallback: pick selected empty cell or cell with fewest candidates.
        if (orderedEmpties.isEmpty()) return null
        val fallbackTarget = if (selectedIndex != null && board[selectedIndex] == 0) {
            selectedIndex
        } else {
            orderedEmpties.minBy { idx ->
                val count = Integer.bitCount(candidateMasks[idx])
                if (count == 0) 99 else count
            }
        }
        return SudokuHint(
            technique = HintTechnique.SMART_REVEAL,
            targetIndex = fallbackTarget,
            digit = solution[fallbackTarget],
            unitType = HintUnitType.CELL,
            relatedIndices = emptySet(),
        )
    }

    private fun findHiddenSingle(
        board: IntArray,
        candidateMasks: IntArray,
        units: Array<IntArray>,
        unitType: HintUnitType,
    ): SudokuHint? {
        for (unit in units) {
            for (digit in 1..GRID_SIZE) {
                val bit = bitOf(digit)
                var spot = -1
                var count = 0
                for (idx in unit) {
                    if (board[idx] == digit) {
                        count = 2
                        break
                    }
                    if (board[idx] == 0 && (candidateMasks[idx] and bit) != 0) {
                        spot = idx
                        count++
                        if (count > 1) break
                    }
                }
                if (count == 1 && spot != -1) {
                    return SudokuHint(
                        technique = HintTechnique.HIDDEN_SINGLE,
                        targetIndex = spot,
                        digit = digit,
                        unitType = unitType,
                        relatedIndices = unit.filter { it != spot }.toSet(),
                    )
                }
            }
        }
        return null
    }

    private fun findNakedPair(
        board: IntArray,
        candidateMasks: IntArray,
        notes: IntArray,
    ): SudokuHint? {
        val allUnits = listOf(
            rowIndices to HintUnitType.ROW,
            colIndices to HintUnitType.COLUMN,
            boxIndices to HintUnitType.BOX,
        )
        for ((units, unitType) in allUnits) {
            for (unit in units) {
                val pairs = unit.filter { board[it] == 0 && Integer.bitCount(candidateMasks[it]) == 2 }
                for (a in 0 until pairs.size) {
                    for (b in a + 1 until pairs.size) {
                        val idxA = pairs[a]
                        val idxB = pairs[b]
                        val pairMask = candidateMasks[idxA]
                        if (pairMask != candidateMasks[idxB]) continue
                        val affected = unit.filter { idx ->
                            idx != idxA && idx != idxB && board[idx] == 0 && (notes[idx] and pairMask) != 0
                        }
                        if (affected.isNotEmpty()) {
                            return SudokuHint(
                                technique = HintTechnique.NAKED_PAIR,
                                targetIndex = idxA,
                                digit = 0,
                                unitType = unitType,
                                relatedIndices = setOf(idxB),
                                eliminateFromIndices = affected.toSet(),
                                eliminateMask = pairMask,
                                pairDigits = maskToDigits(pairMask),
                            )
                        }
                    }
                }
            }
        }
        return null
    }
}
