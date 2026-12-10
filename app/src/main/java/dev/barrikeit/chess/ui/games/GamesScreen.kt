package dev.barrikeit.chess.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.ProfileAvatar
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * The Games tab: title bar plus the "search for a game" landing content. The Play action and
 * the game-mode picker live in the host's bottom action bar (see [dev.barrikeit.chess.ui.main.MainScreen]).
 */
@Composable
fun GamesScreen(
    onAccount: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background),
    ) {
        ScreenTitleBar(
            title = stringResource(R.string.app_name),
            leading = {
                ProfileAvatar(onClick = onAccount, background = MainColorPalette.green)
            },
        )

        // Placeholder content rows (lorem ipsum). The Play action lives in the bottom action bar.
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            repeat(5) { index ->
                GamesPlaceholderCard(index = index + 1)
            }
        }
    }
}

@Composable
private fun GamesPlaceholderCard(index: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(MainColorPalette.grey1, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Text(
            text = "Lorem ipsum dolor sit amet $index — consectetur adipiscing elit.",
            style = AppTypography.bodyText,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
internal fun GamesScreenPreview() {
    ChessTheme {
        GamesScreen()
    }
}
