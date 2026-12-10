package dev.barrikeit.chess.ui.games.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.board.toOffset
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.King
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Pawn
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import kotlin.math.roundToInt

/** Settling spring: critically damped so a plain move never overshoots its square. */
private const val SettleStiffness = 700f

/** Slight bounce only when the piece arrives carrying a finger's momentum. */
private const val SettleDampingWithMomentum = 0.85f

/** The piece grows a little while held, so it reads as lifted off the board. */
private const val LiftedScale = 1.12f

@Composable
fun Pieces(
    boardProperties: BoardProperties,
    drag: PieceDrag,
) {
    FadingCapturedPieces(boardProperties)

    boardProperties.toState.board.pieces.forEach { (position, piece) ->
        key(piece) {
            val fromPosition = boardProperties.fromState.board.find(piece)?.position
            val currentOffset = fromPosition?.toCoordinate(boardProperties.isFlipped)
                ?.toOffset(boardProperties.squareSize)

            val targetOffset = position.toCoordinate(boardProperties.isFlipped)
                .toOffset(boardProperties.squareSize)

            val offset = remember {
                Animatable(currentOffset ?: targetOffset, Offset.VectorConverter)
            }
            val isDragged = drag.piece === piece
            val wasDragged = remember { booleanArrayOf(false) }

            // While held, the piece is glued to the finger: 1:1, no animation in between.
            LaunchedEffect(isDragged) {
                if (isDragged) {
                    wasDragged[0] = true
                    snapshotFlow { drag.offset }.collect { offset.snapTo(it) }
                }
            }
            // Otherwise (a move, or a released drag) spring to the square. The spring starts from
            // wherever the piece is on screen right now, so it can be interrupted at any moment, and
            // inherits the finger's velocity when it comes from a drag.
            LaunchedEffect(isDragged, targetOffset, boardProperties.isFlipped) {
                if (isDragged) return@LaunchedEffect
                val velocity = if (wasDragged[0]) drag.releaseVelocity else Offset.Zero
                wasDragged[0] = false
                drag.releaseVelocity = Offset.Zero
                offset.animateTo(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = if (velocity == Offset.Zero) 1f else SettleDampingWithMomentum,
                        stiffness = SettleStiffness,
                        visibilityThreshold = Offset(0.05f, 0.05f),
                    ),
                    initialVelocity = velocity,
                )
            }
            // A flip re-lays the whole board out, so the pieces must follow instantly with it.
            LaunchedEffect(boardProperties.isFlipped) {
                offset.snapTo(targetOffset)
            }

            val scale by animateFloatAsState(
                targetValue = if (isDragged) LiftedScale else 1f,
                animationSpec = spring(dampingRatio = 1f, stiffness = 600f),
                label = "pieceLift",
            )
            val density = LocalDensity.current.density

            Piece(
                piece = piece,
                squareSize = boardProperties.squareSize,
                description = pieceDescription(piece, position),
                modifier = Modifier
                    // Held or still travelling: draw above every other piece.
                    .zIndex(if (isDragged || offset.isRunning) 1f else 0f)
                    .offset {
                        IntOffset(
                            (offset.value.x * density).roundToInt(),
                            (offset.value.y * density).roundToInt(),
                        )
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    })
        }
    }
}

/**
 * Pieces that left the board with the last move fade out where they stood, instead of
 * vanishing in the same frame the capturing piece starts to move.
 */
@Composable
private fun FadingCapturedPieces(boardProperties: BoardProperties) {
    val toBoard = boardProperties.toState.board
    boardProperties.fromState.board.pieces.forEach { (position, piece) ->
        if (toBoard.find(piece) != null) return@forEach
        key(piece) {
            val alpha = remember { Animatable(1f) }
            LaunchedEffect(Unit) { alpha.animateTo(0f, tween(durationMillis = 180)) }
            if (alpha.value > 0f) {
                val offset = position.toCoordinate(boardProperties.isFlipped)
                    .toOffset(boardProperties.squareSize)
                Piece(
                    piece = piece,
                    squareSize = boardProperties.squareSize,
                    // Gone as far as the player is concerned, so it isn't announced.
                    description = null,
                    modifier = Modifier
                        .offset(Dp(offset.x), Dp(offset.y))
                        .graphicsLayer { this.alpha = alpha.value })
            }
        }
    }
}

private fun pieceDescription(piece: Piece, position: Position): String = "${
    piece.side.name.lowercase().replaceFirstChar { it.uppercase() }
} " + "${piece.javaClass.simpleName.lowercase()}, " + "${position.file().notation.lowercase()}${position.rank}"

@Composable
fun Piece(
    piece: Piece,
    squareSize: Dp,
    modifier: Modifier = Modifier,
    description: String? = "${piece.side} ${piece.javaClass.simpleName}",
) {
    key(piece) {
        Box(
            contentAlignment = Alignment.Center, modifier = modifier.size(squareSize, squareSize)
        ) {
            Icon(
                painter = painterResource(id = piece.asset),
                tint = Color.Unspecified,
                contentDescription = description
            )
        }
    }
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun PiecesPreview() {
    ChessTheme {
        Column {
            listOf(Side.WHITE, Side.BLACK).forEach { side ->
                Row(Modifier.background(BoardColorPalette.light)) {
                    listOf(
                        King(side), Queen(side), Rook(side), Bishop(side), Knight(side), Pawn(side)
                    ).forEach { Piece(piece = it, squareSize = 48.dp) }
                }
            }
        }
    }
}
