package dev.barrikeit.chess.ui.games.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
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

@Composable
fun Status(
    gameState: GameState,
    onBack: (() -> Unit)? = null,
    transitionSettled: Boolean = true,
) {
    // The bar changes between cream and green each turn; ease it instead of flashing a full
    // brightness jump, and let the system bars follow the same colour. While the screen is
    // sliding in or out it stays the neutral grey of the screens around it, so the status bar
    // doesn't light up (or stay lit) before the screen it belongs to has arrived.
    val barColor by animateColorAsState(
        targetValue = when {
            !transitionSettled -> MainColorPalette.grey3
            gameState.currentSnapshotState.turn == Side.WHITE -> BoardColorPalette.light
            else -> BoardColorPalette.dark
        },
        // Going neutral is instant: the system status bar can't slide with the screen, so it must
        // not linger in the turn colour while the screen leaves. Coming back to colour eases.
        animationSpec = if (transitionSettled) tween(durationMillis = 250) else snap(),
        label = "turnBar",
    )
    if (gameState.resolution == GameStatus.IN_PROGRESS) {
        // The bottom of this screen is the dark controls bar, whatever colour the turn bar is.
        StatusBar(color = barColor, navigationBarColor = MainColorPalette.grey3)
    }
    // The status text color also tints the optional back icon so they stay consistent.
    val statusColor by animateColorAsState(
        targetValue = if (transitionSettled) BoardColorPalette.text else MainColorPalette.headings,
        animationSpec = if (transitionSettled) tween(durationMillis = 250) else snap(),
        label = "turnBarContent",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // The coloured bar runs behind the system status bar; its content sits below it.
            .background(color = barColor)
            .statusBarsPadding()
            .height(TitleBarHeight), contentAlignment = Alignment.Center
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
