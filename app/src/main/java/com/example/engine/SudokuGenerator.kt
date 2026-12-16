package com.example.engine

import com.example.engine.SudokuCoords.CELL_COUNT
import com.example.engine.SudokuCoords.boxIndices
import kotlin.random.Random

object SudokuGenerator {

    fun generate(difficulty: Difficulty, random: Random = Random.Default): GeneratedPuzzle {
        val targetClues = random.nextInt(difficulty.targetClues.first, difficulty.targetClues.last + 1)
        var bestPuzzle: GeneratedPuzzle? = null

        val maxAttempts = when (difficulty) {
            Difficulty.EASY, Difficulty.MEDIUM -> 3
            Difficulty.HARD -> 5
            Difficulty.EXPERT -> 8
        }

        repeat(maxAttempts) {
            val solution = generateCompleteBoard(random)
            val puzzle = digHoles(
                solution = solution,
                targetClues = targetClues,
                symmetrical = difficulty.symmetricalRemovals,
                random = random,
            )
            val clues = puzzle.count { it != 0 }
            val candidate = GeneratedPuzzle(
                difficulty = difficulty,
                puzzle = puzzle,
                solution = solution,
                clueCount = clues,
            )
            if (clues in difficulty.targetClues) {
                return candidate
            }
            if (bestPuzzle == null ||
                kotlin.math.abs(clues - targetClues) < kotlin.math.abs(bestPuzzle!!.clueCount - targetClues)
            ) {
                bestPuzzle = candidate
            }
        }

        return checkNotNull(bestPuzzle)
    }

    fun generateCompleteBoard(random: Random = Random.Default): IntArray {
        val board = IntArray(CELL_COUNT)
        // Diagonal 3x3 boxes (0, 4, 8) are independent and can be filled immediately.
        val digits = intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9)
        for (box in intArrayOf(0, 4, 8)) {
            shuffleInPlace(digits, random)
            val indices = boxIndices[box]
            for (i in 0 until 9) {
                board[indices[i]] = digits[i]
            }
        }
        return checkNotNull(SudokuSolver.solve(board, random))
    }

    private fun digHoles(
        solution: IntArray,
        targetClues: Int,
        symmetrical: Boolean,
        random: Random,
    ): IntArray {
        val puzzle = solution.copyOf()
        var remainingClues = CELL_COUNT

        if (symmetrical) {
            // Pair each index with its 180-degree rotated mirror (0..40) for balanced layouts.
            val pairs = IntArray(41) { it }
            shuffleInPlace(pairs, random)
            for (idx in pairs) {
                if (remainingClues <= targetClues) break
                val mirror = CELL_COUNT - 1 - idx
                if (idx == mirror) {
                    val saved = puzzle[idx]
                    if (saved == 0) continue
                    puzzle[idx] = 0
                    if (SudokuSolver.hasUniqueSolution(puzzle)) {
                        remainingClues -= 1
                    } else {
                        puzzle[idx] = saved
                    }
                } else {
                    if (remainingClues - 2 < targetClues) continue
                    val savedA = puzzle[idx]
                    val savedB = puzzle[mirror]
                    if (savedA == 0 || savedB == 0) continue
                    puzzle[idx] = 0
                    puzzle[mirror] = 0
                    if (SudokuSolver.hasUniqueSolution(puzzle)) {
                        remainingClues -= 2
                    } else {
                        puzzle[idx] = savedA
                        puzzle[mirror] = savedB
                    }
                }
            }
        }

        // Single-cell refinement pass if symmetry alone could not reach targetClues.
        if (remainingClues > targetClues) {
            val order = IntArray(CELL_COUNT) { it }
            shuffleInPlace(order, random)
            for (idx in order) {
                if (remainingClues <= targetClues) break
                val saved = puzzle[idx]
                if (saved == 0) continue
                puzzle[idx] = 0
                if (SudokuSolver.hasUniqueSolution(puzzle)) {
                    remainingClues -= 1
                } else {
                    puzzle[idx] = saved
                }
            }
        }

        return puzzle
    }

    private fun shuffleInPlace(array: IntArray, random: Random) {
        for (i in array.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = array[i]
            array[i] = array[j]
            array[j] = tmp
        }
    }
}
