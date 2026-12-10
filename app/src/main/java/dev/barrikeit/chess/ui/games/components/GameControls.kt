package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * Bottom navigation bar for the game: options, chat, step back, step forward.
 * Styled like the app's main navigation bar (grey3 background, evenly spaced icons).
 */
@Composable
fun GameControls(
    gameScreenState: GameScreenState,
    onOptions: () -> Unit,
    onChat: () -> Unit,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MainColorPalette.grey3)
            // The bar's colour runs behind the gesture area; the icons sit above it.
            .navigationBarsPadding()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        NavBarIcon(
            painter = painterResource(R.drawable.ic_menu),
            contentDescription = stringResource(R.string.action_options),
            onClick = onOptions,
        )
        NavBarIcon(
            painter = rememberVectorPainter(Icons.Filled.ChatBubbleOutline),
            contentDescription = stringResource(R.string.action_chat),
            onClick = onChat,
        )
        NavBarIcon(
            painter = painterResource(R.drawable.ic_arrow_left),
            contentDescription = stringResource(R.string.action_previous_move),
            onClick = onStepBack,
            enabled = gameScreenState.gameState.hasPrevIndex,
        )
        NavBarIcon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = stringResource(R.string.action_next_move),
            onClick = onStepForward,
            enabled = gameScreenState.gameState.hasNextIndex,
        )
    }
}

@Composable
private fun NavBarIcon(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = if (enabled) MainColorPalette.headings else MainColorPalette.disabled,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF2A2825)
@Composable
internal fun GameControlsPreview() {
    ChessTheme {
        GameControls(
            gameScreenState = GameScreenState(),
            onOptions = {},
            onChat = {},
            onStepBack = {},
            onStepForward = {},
        )
    }
}
