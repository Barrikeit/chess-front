package dev.barrikeit.chess.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.components.Board
import dev.barrikeit.chess.ui.games.components.GameControls
import dev.barrikeit.chess.ui.games.components.MoveList
import dev.barrikeit.chess.ui.games.components.PlayerStrip
import dev.barrikeit.chess.ui.games.components.Status
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

private const val SpaceAboveBoard = 0.5f
private const val SpaceBelowBoard = 1f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameScreenViewModel = viewModel(),
    onBack: () -> Unit = {},
) {
    var isFlipped by rememberSaveable { mutableStateOf(false) }
    val gameScreenState = viewModel.state
    val gameController = viewModel.gameController
    Scaffold(topBar = {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Status(
                gameState = gameScreenState.value.gameState,
                onBack = onBack,
            )
            MoveList(
                moves = gameScreenState.value.gameState.moves(),
                selectedItemIndex = gameScreenState.value.gameState.currentIndex - 1,
                modifier = Modifier.fillMaxWidth(),
                background = MainColorPalette.grey1,
            ) {
                gameController.goToMove(it)
            }
        }
    }, bottomBar = {
        GameControls(
            gameScreenState = gameScreenState.value,
            onOptions = { gameController.openGameDialog() },
            onChat = { /* chat is not available yet */ },
            onStepBack = { gameController.stepBackward() },
            onStepForward = { gameController.stepForward() },
        )
    }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MainColorPalette.grey1)
                .padding(innerPadding),
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(modifier = Modifier.weight(SpaceAboveBoard))
            PlayerStrip(
                name = "baranmorningstar",
                rating = 608,
                gameState = gameScreenState.value.gameState,
                side = if (isFlipped) Side.WHITE else Side.BLACK,
                time = "0:15.5",
                flag = "🇹🇷",
            )
            Spacer(modifier = Modifier.weight(SpaceAboveBoard))
            Board(
                gameScreenState = gameScreenState.value,
                gameController = gameController,
                isFlipped = isFlipped
            )
            Spacer(modifier = Modifier.weight(SpaceBelowBoard))
            PlayerStrip(
                name = "barrikeit",
                rating = 621,
                gameState = gameScreenState.value.gameState,
                side = if (isFlipped) Side.BLACK else Side.WHITE,
                time = "0:00.1",
                flag = "🇪🇸",
                tags = listOf("??"),
            )
            Spacer(modifier = Modifier.weight(SpaceBelowBoard))
        }
        Dialogs(
            gamePlayState = gameScreenState.value,
            gameController = gameController,
            onFlipBoard = { isFlipped = !isFlipped },
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GamePreview() {
    ChessTheme {
        val viewModel = GameScreenViewModel()
        viewModel.gameController.apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.D7, Position.D5)
            applyMove(Position.D2, Position.D3)
            applyMove(Position.E7, Position.E6)
            applyMove(Position.B1, Position.C3)
            applyMove(Position.F8, Position.B4)
            applyMove(Position.C1, Position.G5)
            applyMove(Position.B4, Position.C3)
            onClick(Position.A1)
            onClick(Position.G5)
            applyMove(Position.G5, Position.D2)
            applyMove(Position.C3, Position.D2)
            applyMove(Position.D1, Position.D2)
            applyMove(Position.G8, Position.F6)
            onClick(Position.E1)
            applyMove(Position.E1, Position.C1)
            onClick(Position.E8)
        }

        GameScreen(viewModel = viewModel)
    }
}