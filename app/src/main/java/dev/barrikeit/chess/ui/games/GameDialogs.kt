package dev.barrikeit.chess.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.ActionSheet
import dev.barrikeit.chess.ui.common.SheetItem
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
        val gameState = gameScreenState.gameState
        val inProgress = gameState.resolution == GameStatus.IN_PROGRESS
        // Anything that throws the current game away asks twice; the sheet does the asking.
        val hasProgress = inProgress && gameState.states.size > 1
        ActionSheet(
            onDismiss = { gameController.closeGameDialog() },
            items = listOfNotNull(
                SheetItem(
                    label = stringResource(R.string.game_new),
                    confirmLabel = if (hasProgress) stringResource(R.string.game_new_confirm) else null,
                    onClick = { gameController.reset() },
                ),
                if (inProgress) SheetItem(
                    label = stringResource(R.string.game_draw),
                    confirmLabel = stringResource(R.string.game_draw_confirm),
                    onClick = { gameController.endGame(GameStatus.DRAW) },
                ) else null,
                if (inProgress) SheetItem(
                    label = stringResource(R.string.game_resignation),
                    destructive = true,
                    confirmLabel = stringResource(R.string.game_resignation_confirm),
                    onClick = { gameController.endGame(GameStatus.RESIGNATION) },
                ) else null,
                SheetItem(
                    label = stringResource(R.string.game_rotate_board),
                    onClick = onFlipBoard,
                ),
            ),
        )
    }
}

/** Resigning from the action bar: a one-row sheet, so it can't be done by a stray tap. */
@Composable
fun ResignSheet(
    onResign: () -> Unit,
    onDismiss: () -> Unit,
) {
    ActionSheet(
        onDismiss = onDismiss,
        items = listOf(
            SheetItem(
                label = stringResource(R.string.game_resignation),
                destructive = true,
                onClick = onResign,
            ),
        ),
    )
}

@Composable
fun ManagedPromotionDialog(
    gameScreenState: GameScreenState,
    gameController: GameController,
) {
    if (gameScreenState.gameUiState.showPromotionDialog) {
        PromotionDialog(
            side = gameController.toMove,
            onPieceSelected = { gameController.onPromotionPieceSelected(it) },
            onCancel = { gameController.onPromotionCancelled() },
        )
    }
}
