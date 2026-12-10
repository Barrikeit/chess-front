package dev.barrikeit.chess.ui.games

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.components.Board
import dev.barrikeit.chess.ui.games.components.MoveBubble
import dev.barrikeit.chess.ui.games.components.PlayerStrip
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.preview.sampleGameViewModel
import dev.barrikeit.chess.ui.theme.ChessTheme

private const val SpaceAboveBoard = 1.65f
private const val SpaceBelowBoard = 0.35f

/**
 * One person playing against the bot. The board sits low, with the opponent above it: its avatar,
 * a bubble announcing the move just played, and the pieces it has captured. Yours aren't listed.
 */
@Composable
fun BotGameScreen(
    viewModel: GameScreenViewModel = viewModel(),
    transitionSettled: Boolean = true,
    onBack: () -> Unit = {},
) {
    GameFrame(
        viewModel = viewModel,
        transitionSettled = transitionSettled,
        onBack = onBack,
    ) { state, controller, isFlipped ->
        BotGameBody(state, controller, isFlipped)
    }
}

/** The area between the bars: bubble, opponent strip, then the board low on the screen. */
@Composable
fun ColumnScope.BotGameBody(
    gameScreenState: GameScreenState,
    gameController: GameController,
    isFlipped: Boolean,
) {
    Spacer(modifier = Modifier.weight(SpaceAboveBoard))
    MoveBubble(gameState = gameScreenState.gameState)
    PlayerStrip(
        name = "Bot",
        gameState = gameScreenState.gameState,
        side = if (isFlipped) Side.WHITE else Side.BLACK,
    )
    Board(
        gameScreenState = gameScreenState,
        gameController = gameController,
        isFlipped = isFlipped,
    )
    Spacer(modifier = Modifier.weight(SpaceBelowBoard))
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, widthDp = 360, heightDp = 600, backgroundColor = 0xFF211F1C)
@Composable
internal fun BotGameBodyPreview() {
    ChessTheme {
        val viewModel = sampleGameViewModel()
        Column(modifier = Modifier
            .fillMaxWidth()
            .height(600.dp)) {
            BotGameBody(
                gameScreenState = viewModel.state.value,
                gameController = viewModel.gameController,
                isFlipped = false,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760, backgroundColor = 0xFF211F1C)
@Composable
internal fun BotGameScreenPreview() {
    ChessTheme { BotGameScreen(viewModel = sampleGameViewModel()) }
}
