package dev.barrikeit.chess.ui.preview

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.ui.games.GameScreenViewModel
import dev.barrikeit.chess.ui.games.components.BoardProperties
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import dev.barrikeit.chess.ui.games.states.GameUiState

/**
 * Sample data shared by every `@Preview` and by the developer gallery, so each preview shows the
 * same positions and there is one place to change them.
 */

/** A mid-game position with a capture on each side (white took d5, then black's knight moved). */
internal fun sampleGameState(): GameScreenState = play(
    Position.E2 to Position.E4,
    Position.D7 to Position.D5,
    Position.E4 to Position.D5,
    Position.G8 to Position.F6,
)

/** Fool's mate: black has just checkmated, so white's king is in check. */
internal fun sampleCheckmateState(): GameScreenState = play(
    Position.F2 to Position.F3,
    Position.E7 to Position.E5,
    Position.G2 to Position.G4,
    Position.D8 to Position.H4,
)

/** The opening position with the white a-pawn pushed and the black a-pawn selected. */
internal fun sampleSelectionState(): GameScreenState {
    var state = GameScreenState()
    GameController({ state }, { state = it }).apply {
        applyMove(Position.A2, Position.A3)
        onClick(Position.A7)
    }
    return state
}

/** A view model holding [sampleGameState]'s moves, for previewing whole screens. */
internal fun sampleGameViewModel(): GameScreenViewModel = GameScreenViewModel().apply {
    gameController.apply {
        applyMove(Position.E2, Position.E4)
        applyMove(Position.D7, Position.D5)
        applyMove(Position.E4, Position.D5)
        applyMove(Position.G8, Position.F6)
    }
}

/** Board properties for previewing a single square or piece, with no game behind them. */
internal fun sampleBoardProperties(
    isFlipped: Boolean = false,
    squareSize: Dp = 64.dp,
): BoardProperties {
    val snapshot = GameSnapshotState()
    return BoardProperties(
        fromState = snapshot,
        toState = snapshot,
        gameUiState = GameUiState(snapshot),
        isFlipped = isFlipped,
        onClick = {},
        canDrag = { false },
        onDrop = { _, _ -> false },
        squareSize = squareSize,
    )
}

private fun play(vararg moves: Pair<Position, Position>): GameScreenState {
    var state = GameScreenState()
    GameController({ state }, { state = it }).apply {
        moves.forEach { (from, to) -> applyMove(from, to) }
    }
    return state
}
