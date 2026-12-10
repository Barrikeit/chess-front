package dev.barrikeit.chess.ui.games.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.domain.model.board.Coordinate
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.moves.MoveEffect
import dev.barrikeit.chess.domain.model.pieces.King
import dev.barrikeit.chess.ui.preview.sampleBoardProperties
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme

/**
 * The board's squares. They only draw: every touch is handled once, on the whole board (see
 * `Board`), so a tap, a drag and a drop all go through the same gesture.
 */
@Composable
fun Squares(
    boardProperties: BoardProperties,
    drag: PieceDrag,
) {
    // The side to move is in check (or mated) after the last move: its king's square glows.
    val checkedKing = remember(boardProperties.toState) {
        val state = boardProperties.toState
        val effect = state.lastMove?.effect
        if (effect == MoveEffect.CHECK || effect == MoveEffect.CHECKMATE) {
            state.board.find<King>(state.turn).firstOrNull()?.position
        } else null
    }
    Position.values().forEach { position ->
        key(position) {
            val squareProperties = remember(boardProperties) {
                SquareProperties(
                    position = position,
                    isHighlighted = position in boardProperties.gameUiState.highlightedPositions,
                    isCheck = position == checkedKing,
                    isPossibleMove = position in boardProperties.gameUiState.possibleMovesWithoutCaptures,
                    isPossibleCapture = position in boardProperties.gameUiState.possibleCaptures,
                    boardProperties = boardProperties
                )
            }
            Square(
                squareProperties = squareProperties,
                drag = drag,
            )
        }
    }
}

@Composable
fun Square(
    squareProperties: SquareProperties,
    drag: PieceDrag,
) {
    Box(
        modifier = Modifier
            .offset(
                Dp((squareProperties.coordinate.x - 1) * squareProperties.boardProperties.squareSize.value),
                Dp((squareProperties.coordinate.y - 1) * squareProperties.boardProperties.squareSize.value)
            )
    ) {
        /**
         * Square background color
         */
        Canvas(squareProperties.sizeModifier) {
            drawRect(color = if (squareProperties.position.isDarkSquare()) BoardColorPalette.dark else BoardColorPalette.light)
        }

        /**
         * Square highlight
         */
        if (squareProperties.isHighlighted) {
            Canvas(squareProperties.sizeModifier) {
                drawRect(
                    color = if (squareProperties.position.isDarkSquare()) BoardColorPalette.highlightedOnDark else BoardColorPalette.highlightedOnLight,
                    size = size,
                    alpha = 0.75f
                )
            }
        }

        /**
         * King in check: a red glow that eases in (rare and meaningful, so it earns motion)
         */
        if (squareProperties.isCheck) {
            CheckGlow(squareProperties.sizeModifier)
        }

        /**
         * Square position labels — coloured as the opposite of the square they sit on.
         */
        val labelColor = if (squareProperties.position.isDarkSquare()) {
            BoardColorPalette.light
        } else {
            BoardColorPalette.dark
        }
        if (squareProperties.coordinate.y == Coordinate.max.y) {
            PositionLabel(
                text = squareProperties.position.file().notation.lowercase(),
                textColor = labelColor,
                alignment = Alignment.BottomEnd,
                modifier = squareProperties.sizeModifier
            )
        }
        if (squareProperties.coordinate.x == Coordinate.min.x) {
            PositionLabel(
                text = squareProperties.position.rank.toString(),
                textColor = labelColor,
                alignment = Alignment.TopStart,
                modifier = squareProperties.sizeModifier
            )
        }

        /**
         * Square possible move or capture
         */
        if (squareProperties.isPossibleMove) {
            MoveMarker(
                isHovered = drag.hover == squareProperties.position,
                hoverScale = 1.5f,
                radius = { size.minDimension / 6f },
                drawStyle = { Fill },
                modifier = squareProperties.sizeModifier
            )
        } else if (squareProperties.isPossibleCapture) {
            MoveMarker(
                isHovered = drag.hover == squareProperties.position,
                hoverScale = 1.12f,
                radius = { size.minDimension / 3f },
                drawStyle = { Stroke(width = size.minDimension / 12f) },
                modifier = squareProperties.sizeModifier
            )
        }
    }
}

@Composable
private fun CheckGlow(modifier: Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(260, easing = EaseOutCubic)) }
    Canvas(modifier = modifier) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    BoardColorPalette.check.copy(alpha = 0.95f * progress.value),
                    BoardColorPalette.check.copy(alpha = 0.55f * progress.value),
                    BoardColorPalette.check.copy(alpha = 0f),
                ),
                center = center,
                radius = size.minDimension * 0.72f,
            ),
        )
    }
}

/**
 * A legal-move dot / capture ring. It grows in when the piece is selected, and swells a little
 * while a dragged piece is over it, so the player sees where the piece will land.
 */
@Composable
private fun MoveMarker(
    isHovered: Boolean,
    hoverScale: Float,
    radius: DrawScope.() -> Float,
    drawStyle: DrawScope.() -> DrawStyle,
    modifier: Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, spring(dampingRatio = 1f, stiffness = 700f))
    }
    val hover by animateFloatAsState(
        targetValue = if (isHovered) hoverScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "markerHover",
    )
    Canvas(modifier = modifier) {
        drawCircle(
            // Black, not dark grey: dark grey all but disappears on the green squares.
            color = Color.Black,
            radius = radius(this) * (0.5f + 0.5f * progress.value) * hover,
            alpha = 0.22f * progress.value,
            style = drawStyle(this)
        )
    }
}

@Composable
fun PositionLabel(
    text: String,
    textColor: Color,
    alignment: Alignment,
    modifier: Modifier,
) {
    Box(
        contentAlignment = alignment,
        modifier = modifier.padding(1.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            // No font padding: the glyph itself sits in the corner instead of floating inside it.
            style = TextStyle(
                lineHeight = 10.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    LineHeightStyle.Alignment.Center,
                    LineHeightStyle.Trim.Both
                ),
            ),
        )
    }
}

// --- Previews -------------------------------------------------------------------------

/** One square cut out of the board, drawn as it would be at [position]. */
@Composable
private fun TileSample(
    position: Position,
    isFlipped: Boolean = false,
    isHighlighted: Boolean = false,
    isCheck: Boolean = false,
    isPossibleMove: Boolean = false,
    isPossibleCapture: Boolean = false,
) {
    val size = 72.dp
    val properties = remember(isFlipped) { sampleBoardProperties(isFlipped, size) }
    val square = SquareProperties(
        position = position,
        isHighlighted = isHighlighted,
        isCheck = isCheck,
        isPossibleMove = isPossibleMove,
        isPossibleCapture = isPossibleCapture,
        boardProperties = properties,
    )
    val drag = remember { PieceDrag() }
    // Square() places itself on the board; shift it back so the tile sits at the origin.
    Box(Modifier
        .size(size)
        .clipToBounds()) {
        Box(
            Modifier.offset(
                Dp(-(square.coordinate.x - 1) * size.value),
                Dp(-(square.coordinate.y - 1) * size.value),
            )
        ) {
            Square(squareProperties = square, drag = drag)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun TilesPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TileSample(Position.E4) // light
            TileSample(Position.D4) // dark
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun TileStatesPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TileSample(Position.E4, isHighlighted = true) // last move / selected
            TileSample(Position.D4, isPossibleMove = true) // legal move dot
            TileSample(Position.E5, isPossibleCapture = true) // legal capture ring
            TileSample(Position.E4, isCheck = true) // king in check
        }
    }
}

/** The file letter sits bottom-right on the bottom row, the rank number top-left on the left column. */
@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun TileCoordinatesPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TileSample(Position.A1) // both labels
            TileSample(Position.H1) // file only
            TileSample(Position.A8) // rank only
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun TileCoordinatesFlippedPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TileSample(Position.H8, isFlipped = true) // both labels
            TileSample(Position.A8, isFlipped = true) // file only
            TileSample(Position.H1, isFlipped = true) // rank only
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun PositionLabelPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier
                .size(72.dp)
                .background(BoardColorPalette.light)) {
                PositionLabel(
                    "a",
                    BoardColorPalette.dark,
                    Alignment.BottomEnd,
                    Modifier.size(72.dp)
                )
                PositionLabel("1", BoardColorPalette.dark, Alignment.TopStart, Modifier.size(72.dp))
            }
            Box(Modifier
                .size(72.dp)
                .background(BoardColorPalette.dark)) {
                PositionLabel(
                    "h",
                    BoardColorPalette.light,
                    Alignment.BottomEnd,
                    Modifier.size(72.dp)
                )
                PositionLabel(
                    "8",
                    BoardColorPalette.light,
                    Alignment.TopStart,
                    Modifier.size(72.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun MoveMarkerPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(false, 1.5f, true), // dot
                Triple(true, 1.5f, true), // dot, a dragged piece is over it
                Triple(false, 1.12f, false), // capture ring
            ).forEach { (hovered, scale, isDot) ->
                Box(Modifier
                    .size(72.dp)
                    .background(BoardColorPalette.dark)) {
                    MoveMarker(
                        isHovered = hovered,
                        hoverScale = scale,
                        radius = { size.minDimension / if (isDot) 6f else 3f },
                        drawStyle = { if (isDot) Fill else Stroke(width = size.minDimension / 12f) },
                        modifier = Modifier.size(72.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun CheckGlowPreview() {
    ChessTheme {
        Box(Modifier
            .size(72.dp)
            .background(BoardColorPalette.light)) {
            CheckGlow(Modifier.size(72.dp))
        }
    }
}
