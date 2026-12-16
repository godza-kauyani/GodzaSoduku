package com.example.engine

import com.example.engine.SudokuCoords.ALL_DIGITS_MASK
import com.example.engine.SudokuCoords.CELL_COUNT
import com.example.engine.SudokuCoords.GRID_SIZE
import com.example.engine.SudokuCoords.bitOf
import com.example.engine.SudokuCoords.boxIndices
import com.example.engine.SudokuCoords.boxOf
import com.example.engine.SudokuCoords.colIndices
import com.example.engine.SudokuCoords.colOf
import com.example.engine.SudokuCoords.peers
import com.example.engine.SudokuCoords.rowIndices
import com.example.engine.SudokuCoords.rowOf
import kotlin.random.Random

object SudokuSolver {

    fun isValidBoardState(board: IntArray): Boolean {
        if (board.size != CELL_COUNT) return false
        val rowMask = IntArray(GRID_SIZE)
        val colMask = IntArray(GRID_SIZE)
        val boxMask = IntArray(GRID_SIZE)
        for (i in 0 until CELL_COUNT) {
            val value = board[i]
            if (value == 0) continue
            if (value !in 1..9) return false
            val bit = bitOf(value)
            val r = rowOf(i)
            val c = colOf(i)
            val b = boxOf(r, c)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return false
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
        }
        return true
    }

    fun isSolved(board: IntArray): Boolean {
        if (!isValidBoardState(board)) return false
        for (v in board) {
            if (v !in 1..9) return false
        }
        return true
    }

    fun candidatesMask(board: IntArray, index: Int): Int {
        if (board[index] != 0) return 0
        var used = 0
        for (peer in peers[index]) {
            val v = board[peer]
            if (v in 1..9) used = used or bitOf(v)
        }
        return ALL_DIGITS_MASK and used.inv()
    }

    fun allCandidateMasks(board: IntArray): IntArray {
        val masks = IntArray(CELL_COUNT)
        for (i in 0 until CELL_COUNT) {
            masks[i] = candidatesMask(board, i)
        }
        return masks
    }

    fun findConflicts(
        board: IntArray,
        puzzle: IntArray,
        solution: IntArray,
        checkAgainstSolution: Boolean,
    ): Set<Int> {
        val conflicts = HashSet<Int>()
        for (i in 0 until CELL_COUNT) {
            val value = board[i]
            if (value == 0) continue
            val isGiven = puzzle[i] != 0
            if (checkAgainstSolution && !isGiven && value != solution[i]) {
                conflicts.add(i)
            }
            for (peer in peers[i]) {
                if (board[peer] == value) {
                    if (!isGiven) conflicts.add(i)
                    if (puzzle[peer] == 0) conflicts.add(peer)
                    // Also highlight the conflicting given digit when a duplicate exists
                    if (!checkAgainstSolution || !isGiven || board[peer] != solution[peer]) {
                        conflicts.add(peer)
                    }
                }
            }
        }
        return conflicts
    }

    fun completedUnitCells(board: IntArray, solution: IntArray, changedIndex: Int): Set<Int> {
        if (board[changedIndex] != solution[changedIndex]) return emptySet()
        val completed = LinkedHashSet<Int>()
        val r = rowOf(changedIndex)
        val c = colOf(changedIndex)
        val b = boxOf(r, c)
        if (isUnitComplete(board, solution, rowIndices[r])) {
            completed.addAll(rowIndices[r].asList())
        }
        if (isUnitComplete(board, solution, colIndices[c])) {
            completed.addAll(colIndices[c].asList())
        }
        if (isUnitComplete(board, solution, boxIndices[b])) {
            completed.addAll(boxIndices[b].asList())
        }
        return completed
    }

    private fun isUnitComplete(board: IntArray, solution: IntArray, indices: IntArray): Boolean {
        for (idx in indices) {
            if (board[idx] == 0 || board[idx] != solution[idx]) return false
        }
        return true
    }

    fun countSolutions(board: IntArray, limit: Int = 2): Int {
        if (board.size != CELL_COUNT) return 0
        val rowMask = IntArray(GRID_SIZE)
        val colMask = IntArray(GRID_SIZE)
        val boxMask = IntArray(GRID_SIZE)
        val working = board.copyOf()
        val empties = IntArray(CELL_COUNT)
        var emptyCount = 0

        for (i in 0 until CELL_COUNT) {
            val v = working[i]
            if (v == 0) {
                empties[emptyCount++] = i
            } else {
                if (v !in 1..9) return 0
                val bit = bitOf(v)
                val r = rowOf(i)
                val c = colOf(i)
                val b = boxOf(r, c)
                if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                    return 0
                }
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        var found = 0

        fun backtrack(remaining: Int) {
            if (found >= limit) return
            if (remaining == 0) {
                found++
                return
            }

            // Pick empty cell with Minimum Remaining Values (MRV)
            var bestPos = -1
            var bestMask = 0
            var bestCount = 10
            for (k in 0 until remaining) {
                val idx = empties[k]
                val r = rowOf(idx)
                val c = colOf(idx)
                val b = boxOf(r, c)
                val avail = ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
                val cnt = Integer.bitCount(avail)
                if (cnt == 0) return
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestMask = avail
                    bestPos = k
                    if (cnt == 1) break
                }
            }

            val cellIdx = empties[bestPos]
            empties[bestPos] = empties[remaining - 1]
            empties[remaining - 1] = cellIdx

            val r = rowOf(cellIdx)
            val c = colOf(cellIdx)
            val b = boxOf(r, c)

            var mask = bestMask
            while (mask != 0 && found < limit) {
                val bit = mask and -mask
                mask = mask xor bit
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                backtrack(remaining - 1)
                rowMask[r] = rowMask[r] xor bit
                colMask[c] = colMask[c] xor bit
                boxMask[b] = boxMask[b] xor bit
            }

            val swapped = empties[bestPos]
            empties[bestPos] = empties[remaining - 1]
            empties[remaining - 1] = swapped
        }

        backtrack(emptyCount)
        return found
    }

    fun hasUniqueSolution(board: IntArray): Boolean = countSolutions(board, limit = 2) == 1

    fun solve(board: IntArray, random: Random? = null): IntArray? {
        if (board.size != CELL_COUNT) return null
        val rowMask = IntArray(GRID_SIZE)
        val colMask = IntArray(GRID_SIZE)
        val boxMask = IntArray(GRID_SIZE)
        val working = board.copyOf()
        val empties = IntArray(CELL_COUNT)
        var emptyCount = 0

        for (i in 0 until CELL_COUNT) {
            val v = working[i]
            if (v == 0) {
                empties[emptyCount++] = i
            } else {
                if (v !in 1..9) return null
                val bit = bitOf(v)
                val r = rowOf(i)
                val c = colOf(i)
                val b = boxOf(r, c)
                if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                    return null
                }
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        val digitBuffer = IntArray(9)

        fun backtrack(remaining: Int): Boolean {
            if (remaining == 0) return true

            var bestPos = -1
            var bestMask = 0
            var bestCount = 10
            for (k in 0 until remaining) {
                val idx = empties[k]
                val r = rowOf(idx)
                val c = colOf(idx)
                val b = boxOf(r, c)
                val avail = ALL_DIGITS_MASK and (rowMask[r] or colMask[c] or boxMask[b]).inv()
                val cnt = Integer.bitCount(avail)
                if (cnt == 0) return false
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestMask = avail
                    bestPos = k
                    if (cnt == 1) break
                }
            }

            val cellIdx = empties[bestPos]
            empties[bestPos] = empties[remaining - 1]
            empties[remaining - 1] = cellIdx

            val r = rowOf(cellIdx)
            val c = colOf(cellIdx)
            val b = boxOf(r, c)

            var len = 0
            var mask = bestMask
            while (mask != 0) {
                val bit = mask and -mask
                mask = mask xor bit
                digitBuffer[len++] = Integer.numberOfTrailingZeros(bit) + 1
            }
            if (random != null && len > 1) {
                for (i in len - 1 downTo 1) {
                    val j = random.nextInt(i + 1)
                    val tmp = digitBuffer[i]
                    digitBuffer[i] = digitBuffer[j]
                    digitBuffer[j] = tmp
                }
            }

            val choices = digitBuffer.copyOf(len)
            for (digit in choices) {
                val bit = bitOf(digit)
                working[cellIdx] = digit
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                if (backtrack(remaining - 1)) return true
                working[cellIdx] = 0
                rowMask[r] = rowMask[r] xor bit
                colMask[c] = colMask[c] xor bit
                boxMask[b] = boxMask[b] xor bit
            }

            val swapped = empties[bestPos]
            empties[bestPos] = empties[remaining - 1]
            empties[remaining - 1] = swapped
            return false
        }

        return if (backtrack(emptyCount)) working else null
    }
}
