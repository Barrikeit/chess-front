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
import dev.barrikeit.chess.ui.games.components.Board
import dev.barrikeit.chess.ui.games.components.CapturedRow
import dev.barrikeit.chess.ui.games.components.CapturedRowHeight
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.preview.sampleGameViewModel
import dev.barrikeit.chess.ui.theme.ChessTheme

/**
 * Two people playing on the same phone. There is no opponent tag, so the board sits in the middle
 * of the screen with one captured-pieces row under it.
 */
@Composable
fun LocalGameScreen(
    viewModel: GameScreenViewModel = viewModel(),
    transitionSettled: Boolean = true,
    onBack: () -> Unit = {},
) {
    GameFrame(
        viewModel = viewModel,
        transitionSettled = transitionSettled,
        onBack = onBack,
    ) { state, controller, isFlipped ->
        LocalGameBody(state, controller, isFlipped)
    }
}

/**
 * The area between the bars: the board, with an equal spacer above the captured row below it so
 * the board itself stays centred.
 */
@Composable
fun ColumnScope.LocalGameBody(
    gameScreenState: GameScreenState,
    gameController: GameController,
    isFlipped: Boolean,
) {
    Spacer(modifier = Modifier.weight(1f))
    Spacer(modifier = Modifier.height(CapturedRowHeight))
    Board(
        gameScreenState = gameScreenState,
        gameController = gameController,
        isFlipped = isFlipped,
    )
    CapturedRow(
        gameState = gameScreenState.gameState,
        isFlipped = isFlipped,
    )
    Spacer(modifier = Modifier.weight(1f))
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, widthDp = 360, heightDp = 560, backgroundColor = 0xFF211F1C)
@Composable
internal fun LocalGameBodyPreview() {
    ChessTheme {
        val viewModel = sampleGameViewModel()
        Column(modifier = Modifier
            .fillMaxWidth()
            .height(560.dp)) {
            LocalGameBody(
                gameScreenState = viewModel.state.value,
                gameController = viewModel.gameController,
                isFlipped = false,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760, backgroundColor = 0xFF211F1C)
@Composable
internal fun LocalGameScreenPreview() {
    ChessTheme { LocalGameScreen(viewModel = sampleGameViewModel()) }
}
