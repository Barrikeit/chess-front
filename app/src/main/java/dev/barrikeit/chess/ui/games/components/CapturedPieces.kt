package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Pawn
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.states.GameMetaData
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlin.math.absoluteValue

@Composable
fun CapturedPieces(
    gameState: GameState,
    capturedBy: Side,
    arrangement: Arrangement.Horizontal,
    scoreAlignment: Alignment.Horizontal,
    background: Color = MainColorPalette.grey3,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
            .padding(top = 2.dp, bottom = 2.dp)
            .background(background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize(),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val capturedPieces = gameState.currentSnapshotState.capturedPieces
                .filter { it.side == capturedBy.opposite() }
                .sortedWith { t1, t2 ->
                    if (t1.value == t2.value) t1.symbol.hashCode() - t2.symbol.hashCode()
                    else t1.value - t2.value
                }

            val score = gameState.currentSnapshotState.score
            val displayScore =
                (capturedBy == Side.BLACK && score < 0) || (capturedBy == Side.WHITE && score > 0)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (scoreAlignment == Alignment.Start && displayScore) {
                    TagChip(text = "+${score.absoluteValue}")
                    Spacer(Modifier.width(6.dp))
                }
                CapturedPieceList(
                    capturedPieces = capturedPieces,
                )
                if (scoreAlignment == Alignment.End && displayScore) {
                    Spacer(Modifier.width(6.dp))
                    TagChip(text = "+${score.absoluteValue}")
                }
            }
        }
    }
}

@Composable
private fun CapturedPieceList(
    capturedPieces: List<Piece>
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((0).dp),
    ) {
        capturedPieces.groupBy { it.symbol }.values.forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                group.forEach { piece -> OutlinedPieceIcon(piece) }
            }
        }
    }
}

/**
 * Renders a captured piece in its natural colour with a contrasting outline so it stays visible on
 * the dark strip: black pieces get a white outline, white pieces a black one. The outline is drawn
 * by painting tinted copies of the asset offset around the piece, then the real piece on top.
 */
@Composable
private fun OutlinedPieceIcon(piece: Piece) {
    val pieceSize = 15.dp
    val stroke = 0.5.dp
    val outline = if (piece.side == Side.BLACK) Color.White else Color.Black

    Box(modifier = Modifier.size(pieceSize), contentAlignment = Alignment.Center) {
        listOf(
            -1 to 0, 1 to 0, 0 to -1, 0 to 1,
            -1 to -1, 1 to -1, -1 to 1, 1 to 1,
        ).forEach { (dx, dy) ->
            Icon(
                painter = painterResource(id = piece.asset),
                tint = outline,
                contentDescription = null,
                modifier = Modifier
                    .size(pieceSize)
                    .offset(x = stroke * dx, y = stroke * dy),
            )
        }
        Icon(
            painter = painterResource(id = piece.asset),
            tint = Color.Unspecified,
            contentDescription = "${piece.side} ${piece.javaClass.simpleName}",
            modifier = Modifier.size(pieceSize),
        )
    }
}

@Preview
@Composable
fun TakenPiecesPreview() {
    ChessTheme {
        CapturedPieces(
            gameState = GameState(
                gameMetaData = GameMetaData.createWithDefaults(),
                states = listOf(
                    GameSnapshotState(
                        capturedPieces = listOf(
                            Pawn(Side.WHITE),
                            Pawn(Side.WHITE),
                            Pawn(Side.WHITE),
                            Pawn(Side.WHITE),
                            Knight(Side.WHITE),
                            Knight(Side.WHITE),
                            Bishop(Side.WHITE),
                            Queen(Side.WHITE),

                            Pawn(Side.BLACK),
                            Pawn(Side.BLACK),
                            Pawn(Side.BLACK),
                            Pawn(Side.BLACK),
                            Knight(Side.BLACK),
                            Rook(Side.BLACK),
                        )
                    )
                )
            ),
            capturedBy = Side.BLACK,
            arrangement = Arrangement.Start,
            scoreAlignment = Alignment.End,
        )
    }
}
