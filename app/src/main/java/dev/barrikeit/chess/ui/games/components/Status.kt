package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.common.TitleBarHeight
import dev.barrikeit.chess.ui.games.controller.GameStatus
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import dev.barrikeit.chess.ui.theme.Montserrat

@Composable
fun Status(
    gameState: GameState,
    onBack: (() -> Unit)? = null,
) {
    if (gameState.resolution == GameStatus.IN_PROGRESS) {
        StatusBar(color = if (gameState.currentSnapshotState.turn == Side.WHITE) BoardColorPalette.light else BoardColorPalette.dark)
    }
    // The status text color also tints the optional back icon so they stay consistent.
    val statusColor = BoardColorPalette.text
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(TitleBarHeight)
            .background(
                color = if (gameState.currentSnapshotState.turn == Side.WHITE) BoardColorPalette.light else BoardColorPalette.dark,
            ), contentAlignment = Alignment.Center
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_left),
                    tint = statusColor,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        }
        val id = when (gameState.resolution) {
            GameStatus.IN_PROGRESS -> when (gameState.toMove) {
                Side.WHITE -> R.string.gameStatus_white_to_move
                Side.BLACK -> R.string.gameStatus_black_to_move
            }

            GameStatus.CHECKMATE, GameStatus.RESIGNATION -> when (gameState.toMove) {
                Side.WHITE -> R.string.gameStatus_black_wins
                Side.BLACK -> R.string.gameStatus_white_wins
            }

            GameStatus.DRAW -> R.string.gameStatus_draw
            GameStatus.STALEMATE -> R.string.gameStatus_stalemate
            GameStatus.DRAW_BY_REPETITION -> R.string.gameStatus_draw_by_repetition
            GameStatus.INSUFFICIENT_MATERIAL -> R.string.gameStatus_insufficient_material
        }
        Text(
            text = stringResource(id),
            style = AppTypography.heading3.copy(
                color = statusColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StatusPreview() {
    val state = GameScreenState().gameState
    ChessTheme {
        Status(gameState = state, onBack = {})
    }
}
