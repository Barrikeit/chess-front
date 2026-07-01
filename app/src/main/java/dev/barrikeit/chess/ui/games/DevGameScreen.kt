package dev.barrikeit.chess.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.barrikeit.chess.R
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.games.components.Board
import dev.barrikeit.chess.ui.games.components.MoveList
import dev.barrikeit.chess.ui.games.components.PlayerStrip
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlin.math.absoluteValue

private const val SpaceAboveBoard = 1.65f
private const val SpaceBelowBoard = 0.35f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevGameScreen(
    viewModel: GameScreenViewModel = viewModel(),
    onBack: () -> Unit = {},
) {
    StatusBar(color = BoardColorPalette.background)

    var isFlipped by rememberSaveable { mutableStateOf(false) }
    val gameScreenState = viewModel.state
    val gameController = viewModel.gameController

    Scaffold(
        containerColor = BoardColorPalette.background,
        topBar = { DevTopBar(onBack = onBack) },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                MoveListRow(
                    gameScreenState = gameScreenState.value,
                    onStepBack = { gameController.stepBackward() },
                    onStepForward = { gameController.stepForward() },
                    onMoveSelected = { gameController.goToMove(it) },
                )
                DevActionBar(
                    onOptions = { gameController.openGameDialog() },
                    onResign = { gameController.reset() },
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
            Spacer(modifier = Modifier.weight(SpaceAboveBoard))
            PlayerStrip(name = "Opponent")
            Board(
                gameScreenState = gameScreenState.value,
                gameController = gameController,
                isFlipped = isFlipped,
            )
            DevCapturedRow(
                gameState = gameScreenState.value.gameState,
                isFlipped = isFlipped,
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

@Composable
private fun DevTopBar(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_left),
                tint = MainColorPalette.headings,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_pawn_white),
                tint = MainColorPalette.green,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(text = stringResource(R.string.app_name), style = AppTypography.heading2)
        }
    }
}

/** A single captured-pieces row: enemy's captures on the left, yours on the right. */
@Composable
private fun DevCapturedRow(
    gameState: GameState,
    isFlipped: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(BoardColorPalette.background)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CapturedSide(gameState, capturedBy = if (isFlipped) Side.WHITE else Side.BLACK)
        CapturedSide(gameState, capturedBy = if (isFlipped) Side.BLACK else Side.WHITE)
    }
}

@Composable
private fun CapturedSide(
    gameState: GameState,
    capturedBy: Side,
) {
    val pieces =
        gameState.currentSnapshotState.capturedPieces.filter { it.side == capturedBy.opposite() }
            .sortedWith { a, b ->
                if (a.value == b.value) a.symbol.hashCode() - b.symbol.hashCode() else a.value - b.value
            }
    val score = gameState.currentSnapshotState.score
    val showScore =
        (capturedBy == Side.BLACK && score < 0) || (capturedBy == Side.WHITE && score > 0)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = buildString { pieces.forEach { append(it.symbol) } },
            color = MainColorPalette.headings,
            fontSize = 20.sp,
        )
        if (showScore) {
            Text(
                text = "+${score.absoluteValue}",
                color = MainColorPalette.body,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

@Composable
private fun MoveListRow(
    gameScreenState: GameScreenState,
    onStepBack: () -> Unit,
    onStepForward: () -> Unit,
    onMoveSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BoardColorPalette.background),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepArrow(
            painter = painterResource(R.drawable.ic_arrow_left),
            contentDescription = stringResource(R.string.action_previous_move),
            onClick = onStepBack,
            enabled = gameScreenState.gameState.hasPrevIndex,
        )
        MoveList(
            moves = gameScreenState.gameState.moves(),
            selectedItemIndex = gameScreenState.gameState.currentIndex - 1,
            modifier = Modifier.weight(1f),
            background = BoardColorPalette.background,
            centerSelected = true,
            onMoveSelected = onMoveSelected,
        )
        StepArrow(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = stringResource(R.string.action_next_move),
            onClick = onStepForward,
            enabled = gameScreenState.gameState.hasNextIndex,
        )
    }
}

@Composable
private fun StepArrow(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = if (enabled) MainColorPalette.headings else MainColorPalette.descriptive,
        )
    }
}

@Composable
private fun DevActionBar(
    onOptions: () -> Unit,
    onResign: () -> Unit,
    onHint: () -> Unit,
    onUndo: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BoardColorPalette.background)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        ActionItem(
            painter = painterResource(R.drawable.ic_menu),
            label = stringResource(R.string.action_options),
            onClick = onOptions,
        )
        ActionItem(
            painter = rememberVectorPainter(Icons.Filled.Flag),
            label = stringResource(R.string.game_resignation),
            onClick = onResign,
        )
        ActionItem(
            painter = rememberVectorPainter(Icons.Filled.Lightbulb),
            label = stringResource(R.string.action_hint),
            onClick = onHint,
        )
        ActionItem(
            painter = rememberVectorPainter(Icons.Filled.Undo),
            label = stringResource(R.string.action_undo),
            onClick = onUndo,
        )
    }
}

@Composable
private fun ActionItem(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painter,
            contentDescription = label,
            tint = MainColorPalette.headings,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(text = label, style = AppTypography.caption.copy(color = MainColorPalette.body))
    }
}

// --- Previews -------------------------------------------------------------------------

/** Builds a sample mid-game state (with a couple of captures) for previews. */
private fun sampleGameState(): GameScreenState {
    var state = GameScreenState()
    GameController({ state }, { state = it }).apply {
        applyMove(Position.E2, Position.E4)
        applyMove(Position.D7, Position.D5)
        applyMove(Position.E4, Position.D5)
        applyMove(Position.G8, Position.F6)
    }
    return state
}

@Preview(showBackground = true, backgroundColor = 0xFF262421)
@Composable
private fun DevTopBarPreview() {
    ChessTheme { DevTopBar(onBack = {}) }
}

@Preview(showBackground = true, backgroundColor = 0xFF262421)
@Composable
private fun PlayerStripPreview() {
    ChessTheme { PlayerStrip(name = "Opponent") }
}

@Preview(showBackground = true, backgroundColor = 0xFF262421)
@Composable
private fun DevCapturedRowPreview() {
    ChessTheme {
        DevCapturedRow(gameState = sampleGameState().gameState, isFlipped = false)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF262421)
@Composable
private fun MoveListRowPreview() {
    ChessTheme {
        MoveListRow(
            gameScreenState = sampleGameState(),
            onStepBack = {},
            onStepForward = {},
            onMoveSelected = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF262421)
@Composable
private fun DevActionBarPreview() {
    ChessTheme {
        DevActionBar(onOptions = {}, onResign = {}, onHint = {}, onUndo = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF262421)
@Composable
private fun ActionItemPreview() {
    ChessTheme {
        ActionItem(painter = painterResource(R.drawable.ic_menu), label = "Options", onClick = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun DevGamePreview() {
    ChessTheme {
        DevGameScreen()
    }
}
