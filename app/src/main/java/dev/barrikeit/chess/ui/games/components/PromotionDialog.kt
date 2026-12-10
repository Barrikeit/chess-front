package dev.barrikeit.chess.ui.games.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.barrikeit.chess.R
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.common.rememberHaptics
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * Asks which piece a pawn becomes. Tapping outside or going back cancels the move (the pawn
 * stays where it was), so a slip never traps the player in a choice.
 */
@Composable
fun PromotionDialog(
    side: Side = Side.WHITE,
    onPieceSelected: (Piece) -> Unit,
    onCancel: () -> Unit = {},
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        )
    ) {
        PromotionDialogContent(side, onPieceSelected)
    }
}

@Composable
private fun PromotionDialogContent(
    side: Side = Side.WHITE,
    onClick: (Piece) -> Unit = {}
) {
    val promotionPieces = remember(side) {
        listOf(
            Queen(side),
            Rook(side),
            Bishop(side),
            Knight(side)
        )
    }
    val haptics = rememberHaptics()

    // Arrives with a quick, non-bouncing spring: it appeared because of a tap, not a flick.
    val arrival = remember { Animatable(0f) }
    LaunchedEffect(Unit) { arrival.animateTo(1f, spring(dampingRatio = 1f, stiffness = 500f)) }

    // Black's pieces need a light card to be seen, white's a dark one.
    val onLightCard = side == Side.BLACK
    Column(
        modifier = Modifier
            .graphicsLayer {
                alpha = arrival.value
                val scale = 0.92f + 0.08f * arrival.value
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (onLightCard) MainColorPalette.text else MainColorPalette.grey1)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.promotion_title),
            style = AppTypography.descriptive.copy(
                color = if (onLightCard) MainColorPalette.mainBackground else MainColorPalette.descriptive
            ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            promotionPieces.forEach { piece ->
                val name = piece.javaClass.simpleName
                Piece(
                    piece = piece,
                    squareSize = 64.dp,
                    description = stringResource(R.string.promotion_to, name),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) {
                            haptics.land()
                            onClick(piece)
                        }
                )
            }
        }
    }
}

@Preview
@Composable
internal fun PromotionDialogContentPreview() {
    ChessTheme {
        PromotionDialogContent()
    }
}
