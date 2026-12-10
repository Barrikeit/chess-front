package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.pressScale
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.preview.sampleGameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/*
 * The pieces of a game screen that the local and the bot screens share: the top bar, the move
 * list with its step arrows, and the action bar. They sit on the board's dark background.
 */

/** Back arrow on the left, the app name centred. Reaches behind the system status bar. */
@Composable
fun GameTopBar(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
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

/** The move list with a step arrow on each side. */
@Composable
fun GameMoveRow(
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
internal fun StepArrow(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = if (enabled) MainColorPalette.headings else MainColorPalette.disabled,
        )
    }
}

/** Options, resign, hint and undo. */
@Composable
fun GameActionBar(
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

/** One icon over a caption in the action bar. Shrinks a little while pressed. */
@Composable
fun ActionItem(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .pressScale(interactionSource, pressedScale = 0.94f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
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

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun GameTopBarPreview() {
    ChessTheme { GameTopBar(onBack = {}) }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun GameMoveRowPreview() {
    ChessTheme {
        GameMoveRow(
            gameScreenState = sampleGameState(),
            onStepBack = {},
            onStepForward = {},
            onMoveSelected = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun GameMoveRowEmptyPreview() {
    ChessTheme {
        GameMoveRow(
            gameScreenState = GameScreenState(),
            onStepBack = {},
            onStepForward = {},
            onMoveSelected = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun GameActionBarPreview() {
    ChessTheme {
        GameActionBar(onOptions = {}, onResign = {}, onHint = {}, onUndo = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun ActionItemPreview() {
    ChessTheme {
        ActionItem(painter = painterResource(R.drawable.ic_menu), label = "Options", onClick = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun StepArrowPreview() {
    ChessTheme {
        Row {
            StepArrow(
                painterResource(R.drawable.ic_arrow_left),
                "Previous",
                onClick = {},
                enabled = true
            )
            StepArrow(
                painterResource(R.drawable.ic_arrow_right),
                "Next",
                onClick = {},
                enabled = false
            )
        }
    }
}
