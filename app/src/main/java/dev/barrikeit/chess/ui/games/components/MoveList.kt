package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.moves.AppliedMove
import dev.barrikeit.chess.domain.model.moves.MoveEffect
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

@Composable
fun MoveList(
    moves: List<AppliedMove>,
    selectedItemIndex: Int,
    modifier: Modifier = Modifier,
    background: Color = MainColorPalette.grey3,
    centerSelected: Boolean = false,
    onMoveSelected: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    BoxWithConstraints(
        modifier = modifier
            .height(44.dp)
            .background(background),
        contentAlignment = Alignment.CenterStart,
    ) {
        // When centring, leave a full viewport of trailing room so even the last move can
        // reach the centre. Otherwise a small trailing pad is enough.
        val trailingPadding = if (centerSelected) maxWidth else 16.dp
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = trailingPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(moves) { index, move ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (index % 2 == 0) {
                        StepNumber(index / 2 + 1)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Move(move, index == selectedItemIndex) { onMoveSelected(index) }
                    Spacer(modifier = Modifier.width(if (index % 2 == 1) 18.dp else 10.dp))
                }
            }
        }

        LaunchedEffect(moves.size, selectedItemIndex) {
            if (selectedItemIndex !in moves.indices) return@LaunchedEffect
            if (centerSelected) {
                // Single smooth scroll that centres the current move (dev game only).
                val info = listState.layoutInfo
                val viewport = info.viewportEndOffset - info.viewportStartOffset
                val itemSize =
                    info.visibleItemsInfo.firstOrNull { it.index == selectedItemIndex }?.size
                        ?: info.visibleItemsInfo.firstOrNull()?.size ?: 0
                // Negative offset positions the item's start past the viewport start → centred.
                listState.animateScrollToItem(selectedItemIndex, (itemSize - viewport) / 2)
            } else {
                // Default: just keep the current move in view (no centring).
                listState.animateScrollToItem(selectedItemIndex)
            }
        }
    }
}

@Composable
private fun StepNumber(stepNumber: Int) {
    Text(
        text = "$stepNumber.",
        color = MainColorPalette.body,
        fontWeight = FontWeight.Normal,
    )
}

@Composable
private fun Move(
    move: AppliedMove,
    isSelected: Boolean,
    onClick: () -> Unit = {},
) {
    if (isSelected) {
        val areaColor = when (move.effect) {
            MoveEffect.CHECK -> MainColorPalette.orange
            MoveEffect.CHECKMATE -> MainColorPalette.red
            else -> MainColorPalette.text.copy(alpha = 0.14f)
        }
        // A small highlighted area with a shadow line beneath it. The shadow uses the move's
        // text colour so it stays visible against the move-list background.
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(areaColor)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                MoveText(move)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(MainColorPalette.text),
            )
        }
    } else {
        // Tall enough (the full row) and wide enough to hit with a thumb.
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            MoveText(move)
        }
    }
}

@Composable
private fun MoveText(move: AppliedMove) {
    Text(
        text = move.toString(useFigurineNotation = false, includeResult = true),
        color = MainColorPalette.text,
        fontWeight = FontWeight.Bold,
    )
}

@Preview
@Composable
fun MovesPreview() {
    ChessTheme {
        var gameScreenState = GameScreenState()
        GameController({ gameScreenState }, { gameScreenState = it }).apply {
            applyMove(Position.E2, Position.E4)
            applyMove(Position.D7, Position.D5)
            applyMove(Position.D2, Position.D3)
            applyMove(Position.E7, Position.E6)
            applyMove(Position.B1, Position.C3)
            applyMove(Position.F8, Position.B4)
            applyMove(Position.C1, Position.G5)
            applyMove(Position.B4, Position.C3)
            applyMove(Position.G5, Position.D2)
        }

        MoveList(
            moves = gameScreenState.gameState.moves(),
            selectedItemIndex = gameScreenState.gameState.currentIndex - 1
        ) {}
    }
}
