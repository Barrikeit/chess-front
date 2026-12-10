package dev.barrikeit.chess.ui.games.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.preview.sampleGameState
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlin.math.absoluteValue

val CapturedRowHeight = 36.dp

/**
 * One captured-pieces row for two people sharing a phone: the pieces taken from the top player on
 * the left, the pieces taken from the bottom player on the right.
 */
@Composable
fun CapturedRow(
    gameState: GameState,
    isFlipped: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(CapturedRowHeight)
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

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun CapturedRowPreview() {
    ChessTheme { CapturedRow(gameState = sampleGameState().gameState, isFlipped = false) }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun CapturedRowFlippedPreview() {
    ChessTheme { CapturedRow(gameState = sampleGameState().gameState, isFlipped = true) }
}
