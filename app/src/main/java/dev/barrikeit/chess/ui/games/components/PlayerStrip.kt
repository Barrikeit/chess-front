package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.domain.model.board.Board
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Pawn
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.components.CapturedPieces
import dev.barrikeit.chess.ui.games.components.TagChip
import dev.barrikeit.chess.ui.games.components.TimerBox
import dev.barrikeit.chess.ui.games.states.GameMetaData
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * Player strip shown above/below the board.
 *
 * Minimal by default — just an avatar and the name (as used on the dev game screen). Supplying any
 * of the optional fields turns it into the rich strip used on the networked game screen:
 *  - [rating] / [flag] / [tags] decorate the name row,
 *  - [gameState] + [side] add the captured pieces (the existing [CapturedPieces], which already
 *    shows the `+N` material advantage of the side that has captured more),
 *  - [time] adds the clock ([TimerBox]), highlighted while it is this [side]'s turn.
 */
@Composable
fun PlayerStrip(
    name: String,
    modifier: Modifier = Modifier,
    rating: Int? = null,
    gameState: GameState? = null,
    side: Side? = null,
    time: String? = null,
    flag: String? = null,
    tags: List<String> = emptyList(),
) {
    val showCaptures = gameState != null && side != null
    val rich = rating != null || showCaptures || time != null || flag != null || tags.isNotEmpty()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(side = side)
        Spacer(Modifier.width(8.dp))

        // NOTE: use if/else rather than an early `return@Row` — returning out of a composable
        // lambda corrupts the composer's node stack and crashes (IndexOutOfBounds in endNode).
        if (!rich) {
            Text(text = name, style = AppTypography.bodyHeading)
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = name, style = AppTypography.bodyHeading)
                    rating?.let { Text(text = "($it)", style = AppTypography.descriptive) }
                    flag?.let { Text(text = it, fontSize = 14.sp) }
                    tags.forEach { TagChip(it) }
                }

                if (showCaptures) {
                    CapturedPieces(
                        gameState = gameState!!,
                        capturedBy = side!!,
                        arrangement = Arrangement.Start,
                        scoreAlignment = Alignment.End,
                        background = Color.Transparent,
                    )
                }
            }

            time?.let {
                Spacer(Modifier.width(8.dp))
                TimerBox(time = it, active = gameState?.currentSnapshotState?.turn == side)
            }
        }
    }
}

@Composable
private fun Avatar(side: Side?) {
    val background = when (side) {
        Side.BLACK -> MainColorPalette.darkBackground
        else -> MainColorPalette.whiteBackground
    }
    val color = when (side) {
        Side.BLACK -> MainColorPalette.whiteBackground
        else -> MainColorPalette.darkBackground
    }
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Person,
            tint = color,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1E2024)
@Composable
private fun PlayerStripMinimalPreview() {
    ChessTheme {
        Column {
            PlayerStrip(name = "It's me")
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1E2024, widthDp = 400)
@Composable
private fun PlayerStripRichPreview() {
    ChessTheme {
        Column {
            PlayerStrip(
                name = "baranmorningstar",
                rating = 608,
                gameState = previewState(),
                side = Side.BLACK,
                time = "0:15.5",
                flag = "🇹🇷",
            )
            PlayerStrip(
                name = "barrikeit",
                rating = 621,
                gameState = previewState(),
                side = Side.WHITE,
                time = "0:00.1",
                flag = "🇪🇸",
                tags = listOf("??"),
            )
        }
    }
}

private fun previewState(): GameState {
    val full = Board()
    val board = full.copy(
        pieces = full.pieces.filterKeys {
            it !in setOf(Position.D8, Position.A8, Position.H7)
        },
    )
    return GameState(
        gameMetaData = GameMetaData.createWithDefaults(),
        states = listOf(
            GameSnapshotState(
                board = board,
                capturedPieces = listOf(
                    // captured by black (white pieces)
                    Pawn(Side.WHITE), Pawn(Side.WHITE), Pawn(Side.WHITE),
                    Knight(Side.WHITE), Knight(Side.WHITE),
                    // captured by white (black pieces)
                    Pawn(Side.BLACK), Pawn(Side.BLACK), Bishop(Side.BLACK), Bishop(Side.BLACK),
                    Rook(Side.BLACK), Queen(Side.BLACK),
                ),
            ),
        ),
    )
}
