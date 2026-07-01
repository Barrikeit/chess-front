package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.theme.MainColorPalette

@Composable
fun PromotionDialog(
    side: Side = Side.WHITE,
    onPieceSelected: (Piece) -> Unit,
) {
    MaterialTheme {
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            PromotionDialogContent(side) {
                onPieceSelected(it)
            }
        }
    }
}

@Preview
@Composable
private fun PromotionDialogContent(
    side: Side = Side.WHITE,
    onClick: (Piece) -> Unit = {}
) {
    val promotionPieces = listOf(
        Queen(side),
        Rook(side),
        Bishop(side),
        Knight(side)
    )
    Column(
        modifier = Modifier
            .background(
                color = if (side == Side.WHITE)
                    MainColorPalette.grey1 else MainColorPalette.text,
                shape = MaterialTheme.shapes.medium
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        promotionPieces.forEach { piece ->
            Piece(
                piece = piece,
                squareSize = 48.dp,
                modifier = Modifier.clickable(onClick = { onClick(promotionPieces.first()) })
            )
        }
    }
}
