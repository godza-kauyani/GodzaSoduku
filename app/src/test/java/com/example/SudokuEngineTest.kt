package com.example

import com.example.engine.Difficulty
import com.example.engine.HintTechnique
import com.example.engine.SudokuCoords
import com.example.engine.SudokuGenerator
import com.example.engine.SudokuHintEngine
import com.example.engine.SudokuSolver
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SudokuEngineTest {

    @Test
    fun solverSolvesClassicPuzzleUniquely() {
        val rawPuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val rawSolution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
        val puzzle = SudokuCoords.stringToBoard(rawPuzzle)!!
        val expected = SudokuCoords.stringToBoard(rawSolution)!!

        assertEquals(1, SudokuSolver.countSolutions(puzzle, limit = 2))
        assertTrue(SudokuSolver.hasUniqueSolution(puzzle))
        val solved = SudokuSolver.solve(puzzle)
        assertNotNull(solved)
        assertArrayEquals(expected, solved)
        assertTrue(SudokuSolver.isSolved(solved!!))
    }

    @Test
    fun solverDetectsMultipleSolutions() {
        val empty = IntArray(81)
        assertEquals(2, SudokuSolver.countSolutions(empty, limit = 2))
        assertFalse(SudokuSolver.hasUniqueSolution(empty))
    }

    @Test
    fun generatorProducesValidUniquePuzzlesForAllDifficulties() {
        val rng = Random(42)
        for (difficulty in Difficulty.entries) {
            repeat(2) {
                val generated = SudokuGenerator.generate(difficulty, rng)
                assertTrue("Solution invalid for $difficulty", SudokuSolver.isSolved(generated.solution))
                assertTrue("Puzzle not unique for $difficulty", SudokuSolver.hasUniqueSolution(generated.puzzle))
                assertEquals(generated.clueCount, generated.puzzle.count { it != 0 })
                assertTrue(
                    "Clues ${generated.clueCount} out of expected range for $difficulty",
                    generated.clueCount in (difficulty.targetClues.first - 2)..(difficulty.targetClues.last + 3),
                )
                for (i in 0 until 81) {
                    if (generated.puzzle[i] != 0) {
                        assertEquals(generated.solution[i], generated.puzzle[i])
                    }
                }
            }
        }
    }

    @Test
    fun hintEngineDetectsMistakesBeforeLogicalMoves() {
        val rawPuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val rawSolution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
        val puzzle = SudokuCoords.stringToBoard(rawPuzzle)!!
        val solution = SudokuCoords.stringToBoard(rawSolution)!!
        val board = puzzle.copyOf()
        board[2] = 9 // Should be 4

        val hint = SudokuHintEngine.findHint(board, puzzle, solution, IntArray(81), selectedIndex = 2)
        assertNotNull(hint)
        assertEquals(HintTechnique.FIX_MISTAKE, hint!!.technique)
        assertEquals(2, hint.targetIndex)
        assertEquals(4, hint.digit)
    }

    @Test
    fun hintEngineFindsNakedSingleAndMatchesSolution() {
        val rawSolution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179"
        val solution = SudokuCoords.stringToBoard(rawSolution)!!
        val puzzle = solution.copyOf()
        puzzle[40] = 0 // Center cell (should be 5)
        val board = puzzle.copyOf()

        val hint = SudokuHintEngine.findHint(board, puzzle, solution, IntArray(81), selectedIndex = 40)
        assertNotNull(hint)
        assertEquals(HintTechnique.NAKED_SINGLE, hint!!.technique)
        assertEquals(40, hint.targetIndex)
        assertEquals(solution[40], hint.digit)
    }

    @Test
    fun hintEngineFindsHiddenOrValidMoveOnGeneratedPuzzle() {
        val generated = SudokuGenerator.generate(Difficulty.EASY, Random(7))
        val hint = SudokuHintEngine.findHint(
            board = generated.puzzle.copyOf(),
            puzzle = generated.puzzle,
            solution = generated.solution,
            notes = IntArray(81),
            selectedIndex = null,
        )
        assertNotNull(hint)
        assertTrue(hint!!.digit in 1..9)
        assertEquals(generated.solution[hint.targetIndex], hint.digit)
    }
}
