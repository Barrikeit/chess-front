package dev.barrikeit.chess.ui.puzzles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.ui.common.ProfileAvatar
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * The Puzzles tab: a centered "Puzzles" title over a grid of numbered puzzles. The "Solve
 * problems" action and the extra game-mode dropdown live in the host's bottom action bar.
 *
 * This is a controlled component: [selectedPuzzleId] (null = grid) and [onSelectPuzzle] are owned
 * by the host so the bottom bar can start a puzzle and hide itself while one is open.
 */
@Composable
fun PuzzlesScreen(
    selectedPuzzleId: Int?,
    onSelectPuzzle: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    onAccount: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MainColorPalette.background),
    ) {
        ScreenTitleBar(
            title = "Puzzles",
            onBack = if (selectedPuzzleId != null) {
                { onSelectPuzzle(null) }
            } else {
                null
            },
            leading = {
                if (selectedPuzzleId == null) {
                    ProfileAvatar(onClick = onAccount, background = MainColorPalette.orange)
                }
            },
        )

        if (selectedPuzzleId == null) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items((1..PUZZLE_COUNT).toList()) { number ->
                    PuzzleButton(number = number, onClick = { onSelectPuzzle(number) })
                }
            }
        } else {
            PuzzleScreen(
                puzzleId = selectedPuzzleId,
                onNextPuzzle = { onSelectPuzzle(selectedPuzzleId + 1) },
            )
        }
    }
}

@Composable
private fun PuzzleButton(
    number: Int,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(MainColorPalette.orange)
            .border(width = 2.dp, color = MainColorPalette.orangeShadow, shape = shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = number.toString(),
            color = MainColorPalette.onAccent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
internal fun PuzzlesScreenPreview() {
    ChessTheme {
        PuzzlesScreen(selectedPuzzleId = null, onSelectPuzzle = {})
    }
}
