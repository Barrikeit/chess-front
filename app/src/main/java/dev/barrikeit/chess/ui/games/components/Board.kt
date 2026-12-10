package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.tooling.preview.Preview
import dev.barrikeit.chess.domain.model.board.Coordinate
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.moves.Capture
import dev.barrikeit.chess.domain.model.moves.MoveEffect
import dev.barrikeit.chess.ui.common.Haptics
import dev.barrikeit.chess.ui.common.rememberHaptics
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.preview.sampleCheckmateState
import dev.barrikeit.chess.ui.preview.sampleGameState
import dev.barrikeit.chess.ui.theme.ChessTheme

@Composable
fun Board(
    gameScreenState: GameScreenState,
    gameController: GameController,
    isFlipped: Boolean = false,
) {
    Board(
        BoardProperties(
            fromState = gameScreenState.gameState.lastActiveState,
            toState = gameScreenState.gameState.currentSnapshotState,
            gameUiState = gameScreenState.gameUiState,
            isFlipped = isFlipped,
            onClick = { position -> gameController.onClick(position) },
            canDrag = { position -> gameController.canDrag(position) },
            onDrop = { from, to -> gameController.onDrop(from, to) },
        )
    )
}

@Composable
fun Board(
    boardProperties: BoardProperties,
) {
    val drag = remember { PieceDrag() }
    val haptics = rememberHaptics()
    val latestProperties by rememberUpdatedState(boardProperties)

    MoveHaptics(boardProperties, haptics)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .boardGestures({ latestProperties }, drag, haptics)
    ) {
        val properties = boardProperties.copy(squareSize = maxWidth / 8)
        Squares(boardProperties = properties, drag = drag)
        Pieces(boardProperties = properties, drag = drag)
    }
}

/** A tick when a move lands, heavier for a capture, distinct for check and mate. */
@Composable
private fun MoveHaptics(boardProperties: BoardProperties, haptics: Haptics) {
    val toState = boardProperties.toState
    val isFirstComposition = remember { booleanArrayOf(true) }
    LaunchedEffect(toState) {
        // Opening a screen onto an existing game isn't a move, and neither is stepping through
        // history (there the "from" and "to" states are the same).
        if (isFirstComposition[0]) {
            isFirstComposition[0] = false
            return@LaunchedEffect
        }
        val move = toState.lastMove ?: return@LaunchedEffect
        if (boardProperties.fromState === toState) return@LaunchedEffect
        when {
            move.effect == MoveEffect.CHECKMATE -> haptics.gameOver()
            move.effect == MoveEffect.CHECK -> haptics.check()
            move.boardMove.preMove is Capture -> haptics.capture()
            else -> haptics.land()
        }
    }
}

/**
 * One gesture for the whole board.
 *
 *  - Press on one of your pieces selects it straight away (and shows its moves).
 *  - Drag moves the piece 1:1 under the finger, keeping the point where it was grabbed.
 *    Dropping it on a legal square plays the move; anywhere else springs it home.
 *  - A tap that doesn't drag acts on release, so a finger that slides away cancels it.
 */
private fun Modifier.boardGestures(
    properties: () -> BoardProperties,
    held: PieceDrag,
    haptics: Haptics,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val squarePx = size.width / 8f
        val dpScale = density
        val start = positionAt(down.position, squarePx, properties().isFlipped)
        val draggable = properties().canDrag(start)
        val wasSelected = properties().gameUiState.selectedPosition == start

        // Respond on press, not on release.
        if (draggable && !wasSelected) {
            properties().onClick(start)
            haptics.press()
        }

        var lastCenter = Offset.Zero
        val slopChange: PointerInputChange? = awaitTouchSlopOrCancellation(down.id) { change, _ ->
            if (draggable) change.consume()
        }

        if (slopChange == null) {
            // A tap (or a cancelled press). Selecting already happened on press, so only a
            // second tap on the selected piece (deselect) or a destination square needs handling.
            if (!draggable || wasSelected) properties().onClick(start)
            return@awaitEachGesture
        }
        if (!draggable) return@awaitEachGesture

        val piece = properties().toState.board.pieces[start] ?: return@awaitEachGesture
        val pieceTopLeft = start.toCoordinate(properties().isFlipped).let {
            Offset((it.x - 1) * squarePx, (it.y - 1) * squarePx)
        }
        // Where inside the piece the finger took hold: kept for the whole drag.
        val grab = down.position - pieceTopLeft
        val velocity = VelocityTracker()

        // Resolved against the piece as it's drawn (not the raw finger), and against the squares
        // it can actually go to, so the hover marker and the drop always agree.
        fun landing(center: Offset): Position {
            val props = properties()
            val targets =
                props.gameUiState.possibleCaptures + props.gameUiState.possibleMovesWithoutCaptures
            return snapTarget(center, squarePx, props.isFlipped, start, targets)
        }

        fun follow(change: PointerInputChange) {
            val topLeft = change.position - grab
            lastCenter = topLeft + Offset(squarePx / 2f, squarePx / 2f)
            held.offset = topLeft / dpScale
            held.hover = landing(lastCenter).takeIf { it != start }
            velocity.addPosition(change.uptimeMillis, change.position)
        }

        held.piece = piece
        follow(slopChange)
        val completed = drag(slopChange.id) { change ->
            change.consume()
            follow(change)
        }

        val v = velocity.calculateVelocity()
        held.releaseVelocity = Offset(v.x, v.y) / dpScale
        val target = landing(lastCenter)
        val moved = completed && target != start && properties().onDrop(start, target)
        if (completed && target != start && !moved) haptics.reject()
        // The piece's own spring takes over from here, starting at the finger's position and speed.
        held.piece = null
        held.hover = null
    }
}

/** How far past a legal square (in squares) a piece can be released and still land on it. */
private const val SnapReach = 1.25f

/**
 * Where a piece released with its centre at [center] (pixels) lands: the nearest of [targets]
 * (plus its own square, which means "put it back"), measured centre to centre. Between two squares
 * it goes to the closer one; a bit past the last legal square it still lands there; far from
 * everything it goes home.
 */
private fun snapTarget(
    center: Offset,
    squarePx: Float,
    isFlipped: Boolean,
    start: Position,
    targets: List<Position>,
): Position {
    fun centerOf(position: Position): Offset =
        position.toCoordinate(isFlipped)
            .let { Offset((it.x - 0.5f) * squarePx, (it.y - 0.5f) * squarePx) }

    var best = start
    var bestDistance = (centerOf(start) - center).getDistance()
    for (target in targets.distinct()) {
        val distance = (centerOf(target) - center).getDistance()
        if (distance < bestDistance && distance <= SnapReach * squarePx) {
            best = target
            bestDistance = distance
        }
    }
    return best
}

/** The square under [point] (pixels, relative to the board), whichever way the board faces. */
private fun positionAt(point: Offset, squarePx: Float, isFlipped: Boolean): Position {
    val x = (point.x / squarePx).toInt().coerceIn(0, 7) + 1
    val y = (point.y / squarePx).toInt().coerceIn(0, 7) + 1
    val max = Coordinate.max
    return if (isFlipped) {
        Position.from(file = max.x.toInt() - x + 1, rank = y)
    } else {
        Position.from(file = x, rank = max.y.toInt() - y + 1)
    }
}

@Preview(showBackground = true)
@Composable
fun BoardPreview() {
    ChessTheme {
        var gameScreenState = GameScreenState()
        val gameController = GameController(
            { gameScreenState },
            { gameScreenState = it }
        ).apply {
            applyMove(Position.A2, Position.A3)
            onClick(Position.A7)
        }

        Board(
            gameScreenState = gameScreenState,
            gameController = gameController,
        )
    }
}

@Composable
private fun BoardSample(state: GameScreenState, isFlipped: Boolean) {
    var current = state
    Board(
        gameScreenState = state,
        gameController = GameController({ current }, { current = it }),
        isFlipped = isFlipped,
    )
}

@Preview(showBackground = true)
@Composable
internal fun BoardMidGamePreview() {
    ChessTheme { BoardSample(sampleGameState(), isFlipped = false) }
}

@Preview(showBackground = true)
@Composable
internal fun BoardFlippedPreview() {
    ChessTheme { BoardSample(sampleGameState(), isFlipped = true) }
}

@Preview(showBackground = true)
@Composable
internal fun BoardCheckmatePreview() {
    ChessTheme { BoardSample(sampleCheckmateState(), isFlipped = false) }
}
