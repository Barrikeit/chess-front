package dev.barrikeit.chess.engine

import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Tests for move-history semantics:
 *  - Browsing back through the moves is read-only: it must not change the move list.
 *  - Undo permanently reverts the last move (it disappears from the list) and lets a new
 *    move be played in its place.
 */
class MoveHistoryTest {

    private class Game {
        var state = GameScreenState()
        val controller = GameController(
            getGameScreenState = { state },
            setGameScreenState = { state = it },
        )

        fun moveCount() = state.gameState.moves().size
        fun currentIndex() = state.gameState.currentIndex
    }

    @Test
    fun `playing while browsing history does not modify the move list`() {
        val game = Game()
        game.controller.apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.E7, Position.E5)
        }
        assertEquals(2, game.moveCount())

        // Step back to view the position after 1. e4 (read-only).
        game.controller.stepBackward()
        assertEquals(1, game.currentIndex())

        // Attempting a move while browsing must be ignored.
        game.controller.applyMove(Position.D2, Position.D4)

        assertEquals("move list must be unchanged while browsing", 2, game.moveCount())
        assertEquals("position must be unchanged while browsing", 1, game.currentIndex())
    }

    @Test
    fun `undo removes the last move and allows a new one in its place`() {
        val game = Game()
        game.controller.apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.E7, Position.E5)
        }
        assertEquals(2, game.moveCount())

        // Undo the last move (…e5): it should disappear from the list.
        game.controller.undoMove()
        assertEquals("undo should delete the last move", 1, game.moveCount())
        assertEquals(1, game.currentIndex())

        // A different reply can now be played and becomes the new last move.
        game.controller.applyMove(Position.B8, Position.C6)
        assertEquals(2, game.moveCount())
        assertEquals(2, game.currentIndex())
    }
}
