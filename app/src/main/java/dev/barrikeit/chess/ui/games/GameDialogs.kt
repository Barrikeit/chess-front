package dev.barrikeit.chess.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.ActionSheet
import dev.barrikeit.chess.ui.games.components.PromotionDialog
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.controller.GameStatus
import dev.barrikeit.chess.ui.games.states.GameScreenState

@Composable
fun Dialogs(
    gamePlayState: GameScreenState,
    gameController: GameController,
    onFlipBoard: () -> Unit = {},
) {
    ManagedGameDialog(
        gameScreenState = gamePlayState,
        gameController = gameController,
        onFlipBoard = onFlipBoard,
    )
    ManagedPromotionDialog(
        gameScreenState = gamePlayState,
        gameController = gameController
    )
}

@Composable
fun ManagedGameDialog(
    gameScreenState: GameScreenState,
    gameController: GameController,
    onFlipBoard: () -> Unit,
) {
    if (gameScreenState.gameUiState.showGameDialog) {
        val close = { gameController.closeGameDialog() }
        ActionSheet(
            onDismiss = close,
            items = listOf(
                stringResource(R.string.game_new) to {
                    close()
                    gameController.reset()
                },
                stringResource(R.string.game_draw) to {
                    close()
                    gameScreenState.gameState.currentSnapshotState.gameStatus = GameStatus.DRAW
                    gameController.reset()
                },
                stringResource(R.string.game_resignation) to {
                    close()
                    gameScreenState.gameState.currentSnapshotState.gameStatus = GameStatus.RESIGNATION
                    gameController.reset()
                },
                stringResource(R.string.game_rotate_board) to {
                    close()
                    onFlipBoard()
                },
            ),
        )
    }
}

@Composable
fun ManagedPromotionDialog(
    gameScreenState: GameScreenState,
    gameController: GameController,
) {
    if (gameScreenState.gameUiState.showPromotionDialog) {
        PromotionDialog(gameController.toMove) {
            gameController.onPromotionPieceSelected(it)
        }
    }
}
