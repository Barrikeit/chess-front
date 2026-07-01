package dev.barrikeit.chess.engine

import dev.barrikeit.chess.domain.model.board.Board
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.moves.Promotion
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.King
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Pawn
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.controller.GameStatus
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the chess engine, driven through [GameController] the same way
 * the UI does. These replace the old `gameTests` Compose-preview fixtures.
 */
class ChessEngineTest {

    /** Minimal headless harness: holds state and exposes a controller wired to it. */
    private class Game {
        var state = GameScreenState()
        val controller = GameController(
            getGameScreenState = { state },
            setGameScreenState = { state = it },
        )

        val snapshot: GameSnapshotState get() = state.gameState.currentSnapshotState
        val resolution: GameStatus get() = state.gameState.resolution
    }

    @Test
    fun `scholars mate is detected as checkmate`() {
        val game = Game()
        game.controller.apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.E7, Position.E5)
            applyMove(Position.D1, Position.H5)
            applyMove(Position.B8, Position.C6)
            applyMove(Position.F1, Position.C4)
            applyMove(Position.F8, Position.C5)
            applyMove(Position.H5, Position.F7) // Qxf7#
        }

        assertEquals(GameStatus.CHECKMATE, game.resolution)
    }

    @Test
    fun `king with no moves and no check is stalemate`() {
        val game = Game()
        game.controller.reset(
            GameSnapshotState(
                board = Board(
                    pieces = mapOf(
                        Position.A8 to King(Side.BLACK),
                        Position.G7 to Queen(Side.WHITE),
                        Position.E5 to King(Side.WHITE),
                    )
                ),
                turn = Side.WHITE,
            )
        )
        game.controller.applyMove(Position.G7, Position.C7) // Qc7 stalemates Ka8

        assertEquals(GameStatus.STALEMATE, game.resolution)
    }

    @Test
    fun `king plus bishop versus king is insufficient material`() {
        val game = Game()
        game.controller.reset(
            GameSnapshotState(
                board = Board(
                    pieces = mapOf(
                        Position.A7 to King(Side.BLACK),
                        Position.G8 to Rook(Side.BLACK),
                        Position.G2 to King(Side.WHITE),
                        Position.D5 to Bishop(Side.WHITE),
                    )
                ),
                turn = Side.WHITE,
            )
        )
        game.controller.applyMove(Position.D5, Position.G8) // Bxg8 leaves K+B vs K

        assertEquals(GameStatus.INSUFFICIENT_MATERIAL, game.resolution)
    }

    @Test
    fun `pawn reaching the back rank only has promotion moves`() {
        val game = Game()
        game.controller.reset(
            GameSnapshotState(
                board = Board(
                    pieces = mapOf(
                        Position.A7 to King(Side.BLACK),
                        Position.F8 to Knight(Side.BLACK),
                        Position.G2 to King(Side.WHITE),
                        Position.G7 to Pawn(Side.WHITE),
                    )
                ),
                turn = Side.WHITE,
            )
        )

        val moves = game.snapshot.legalMovesFrom(Position.G7)

        assertTrue("expected at least one move from g7", moves.isNotEmpty())
        assertTrue("every move from g7 should be a promotion", moves.all { it.consequence is Promotion })
        assertEquals(
            "promotions should be the push to g8 and the capture on f8",
            setOf(Position.G8, Position.F8),
            moves.map { it.to }.toSet(),
        )
    }

    @Test
    fun `castling is offered on both sides once the back rank is clear`() {
        val game = Game()
        game.controller.apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.E7, Position.E5)
            applyMove(Position.D2, Position.D4)
            applyMove(Position.D7, Position.D5)
            applyMove(Position.B1, Position.C3)
            applyMove(Position.B8, Position.C6)
            applyMove(Position.G1, Position.F3)
            applyMove(Position.G8, Position.F6)
            applyMove(Position.C1, Position.E3)
            applyMove(Position.C8, Position.E6)
            applyMove(Position.F1, Position.D3)
            applyMove(Position.F8, Position.D6)
            applyMove(Position.D1, Position.D2)
            applyMove(Position.D8, Position.D7)
        }

        val kingTargets = game.snapshot.legalMovesFrom(Position.E1).map { it.to }.toSet()

        assertTrue("queenside castle (O-O-O) should be legal", Position.C1 in kingTargets)
        assertTrue("kingside castle (O-O) should be legal", Position.G1 in kingTargets)
    }

    @Test
    fun `en passant capture is available immediately after a two-square pawn advance`() {
        val game = Game()
        game.controller.apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.B8, Position.C6)
            applyMove(Position.E4, Position.E5)
            applyMove(Position.D7, Position.D5) // black pushes two squares past the e5 pawn
        }

        val pawnTargets = game.snapshot.legalMovesFrom(Position.E5).map { it.to }.toSet()

        assertTrue("e5 pawn should be able to capture en passant on d6", Position.D6 in pawnTargets)
    }
}
