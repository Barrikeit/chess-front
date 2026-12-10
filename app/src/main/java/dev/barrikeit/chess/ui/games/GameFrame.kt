package dev.barrikeit.chess.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.games.components.GameActionBar
import dev.barrikeit.chess.ui.games.components.GameMoveRow
import dev.barrikeit.chess.ui.games.components.GameTopBar
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.controller.GameStatus
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * What the local and the bot game screens have in common: the system bar colour, the top bar, the
 * move list and action bar at the bottom, the game dialogs and the resign confirmation.
 * [content] fills the space between the bars with that screen's own arrangement of the board.
 */
@Composable
fun GameFrame(
    viewModel: GameScreenViewModel,
    transitionSettled: Boolean,
    onBack: () -> Unit,
    content: @Composable ColumnScope.(
        state: GameScreenState,
        controller: GameController,
        isFlipped: Boolean,
    ) -> Unit,
) {
    // Neutral grey while the screen slides in or out, like the screens around it.
    val statusBarColor by animateColorAsState(
        targetValue = if (transitionSettled) BoardColorPalette.background else MainColorPalette.grey3,
        animationSpec = if (transitionSettled) tween(250) else snap(),
        label = "statusBar",
    )
    StatusBar(color = statusBarColor)

    var isFlipped by rememberSaveable { mutableStateOf(false) }
    var confirmingResign by rememberSaveable { mutableStateOf(false) }
    val gameScreenState = viewModel.state
    val gameController = viewModel.gameController

    Scaffold(
        containerColor = BoardColorPalette.background,
        topBar = { GameTopBar(onBack = onBack) },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                GameMoveRow(
                    gameScreenState = gameScreenState.value,
                    onStepBack = { gameController.stepBackward() },
                    onStepForward = { gameController.stepForward() },
                    onMoveSelected = { gameController.goToMove(it) },
                )
                GameActionBar(
                    onOptions = { gameController.openGameDialog() },
                    onResign = {
                        if (gameScreenState.value.gameState.resolution == GameStatus.IN_PROGRESS) {
                            confirmingResign = true
                        }
                    },
                    onHint = { /* hint needs an engine; placeholder for now */ },
                    onUndo = { gameController.undoMove() },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.Center,
        ) {
            content(gameScreenState.value, gameController, isFlipped)
        }
        Dialogs(
            gamePlayState = gameScreenState.value,
            gameController = gameController,
            onFlipBoard = { isFlipped = !isFlipped },
        )
        if (confirmingResign) {
            ResignSheet(
                onResign = { gameController.endGame(GameStatus.RESIGNATION) },
                onDismiss = { confirmingResign = false },
            )
        }
    }
}
