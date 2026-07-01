package dev.barrikeit.chess.puzzles

import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.ui.games.controller.GameStatus
import dev.barrikeit.chess.ui.puzzles.PuzzleStatus
import dev.barrikeit.chess.ui.puzzles.PuzzleScreenViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PuzzleTest {

    @Test
    fun `puzzle 1 is solved by the back-rank mate`() {
        val viewModel = PuzzleScreenViewModel()
        viewModel.load(1)
        viewModel.playSetup() // opponent's intro move (…Kg8)

        assertEquals(PuzzleStatus.IN_PROGRESS, viewModel.status.value)

        viewModel.gameController.applyMove(Position.E1, Position.E8) // Re8#

        assertEquals(PuzzleStatus.SOLVED, viewModel.status.value)
        assertEquals(GameStatus.CHECKMATE, viewModel.state.value.gameState.resolution)
    }

    @Test
    fun `puzzle 1 rejects a move that is not the solution`() {
        val viewModel = PuzzleScreenViewModel()
        viewModel.load(1)
        viewModel.playSetup()

        viewModel.gameController.applyMove(Position.G1, Position.F2) // legal king move, but not the answer

        assertEquals(PuzzleStatus.WRONG, viewModel.status.value)
    }

    @Test
    fun `retry undoes only the wrong move and lets the player continue`() {
        val viewModel = PuzzleScreenViewModel()
        viewModel.load(1)
        viewModel.playSetup()

        viewModel.gameController.applyMove(Position.G1, Position.F2) // wrong
        assertEquals(PuzzleStatus.WRONG, viewModel.status.value)

        viewModel.retryWrongMove()
        assertEquals(PuzzleStatus.IN_PROGRESS, viewModel.status.value)

        // The correct move is now accepted from the same position.
        viewModel.gameController.applyMove(Position.E1, Position.E8) // Re8#
        assertEquals(PuzzleStatus.SOLVED, viewModel.status.value)
    }

    @Test
    fun `puzzle 2 is a multi-move mate solved by the player's two moves`() {
        val viewModel = PuzzleScreenViewModel()
        viewModel.load(2)
        viewModel.playSetup() // opponent's intro move (…Kg8)

        // 1. Qxf7+ — the app should auto-play the forced reply 1...Kh8.
        viewModel.gameController.applyMove(Position.H5, Position.F7)
        assertEquals(PuzzleStatus.IN_PROGRESS, viewModel.status.value)
        // The opponent's king reply was auto-played, so it is White to move again.
        assertEquals(Position.H8, viewModel.state.value.gameState.currentSnapshotState.lastMove?.boardMove?.to)

        // 2. Qf8# — completes the solution.
        viewModel.gameController.applyMove(Position.F7, Position.F8)

        assertEquals(PuzzleStatus.SOLVED, viewModel.status.value)
        assertEquals(GameStatus.CHECKMATE, viewModel.state.value.gameState.resolution)
    }

    @Test
    fun `puzzle 3 is a black mate in two`() {
        val viewModel = PuzzleScreenViewModel()
        viewModel.load(3)
        viewModel.playSetup() // White's intro move Kh1-g1; now Black to move.

        // 1... Qxf2+ — the app auto-plays the forced reply 2.Kh1.
        viewModel.gameController.applyMove(Position.H4, Position.F2)
        assertEquals(PuzzleStatus.IN_PROGRESS, viewModel.status.value)
        assertEquals(Position.H1, viewModel.state.value.gameState.currentSnapshotState.lastMove?.boardMove?.to)

        // 2... Qf1# — completes the solution.
        viewModel.gameController.applyMove(Position.F2, Position.F1)

        assertEquals(PuzzleStatus.SOLVED, viewModel.status.value)
        assertEquals(GameStatus.CHECKMATE, viewModel.state.value.gameState.resolution)
    }

    @Test
    fun `requesting an unauthored puzzle reports it as unavailable`() {
        val viewModel = PuzzleScreenViewModel()
        viewModel.load(4)

        assertNull(viewModel.currentPuzzle)
        assertEquals(PuzzleStatus.UNAVAILABLE, viewModel.status.value)
    }
}
