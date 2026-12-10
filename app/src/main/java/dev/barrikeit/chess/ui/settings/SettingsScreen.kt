package dev.barrikeit.chess.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Divider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** The main Settings screen: a row list leading to account, preferences, and about. */
@Composable
fun SettingsScreen(
    onOpenAccount: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenPreviews: (() -> Unit)? = null,
) {
    // Each row carries its tap action; placeholder rows do nothing yet.
    val settings = listOf(
        "Account" to onOpenAccount,
        "Board & pieces" to {},
        "Sound" to {},
        "Notifications" to {},
        "Language" to {},
        "About" to onOpenAbout,
    ).let { rows ->
        // The developer gallery is only offered when a handler is given (debug builds).
        if (onOpenPreviews != null) rows + ("Developer previews" to onOpenPreviews) else rows
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background),
    ) {
        ScreenTitleBar(title = "More")
        LazyColumn(
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            items(settings) { (label, onClick) ->
                SettingRow(label = label, onClick = onClick)
                Divider(color = MainColorPalette.grey1)
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, onClick: () -> Unit = {}) {
    Text(
        text = label,
        style = AppTypography.heading3,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
internal fun SettingsScreenPreview() {
    ChessTheme {
        SettingsScreen()
    }
}

@Preview(showBackground = true)
@Composable
internal fun SettingRowPreview() {
    ChessTheme {
        SettingRow(label = "Account")
    }
}
