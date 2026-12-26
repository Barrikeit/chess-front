package dev.barrikeit.chess.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

private class Setting(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

/** The main Settings screen: grouped rows leading to account, preferences, and about. */
@Composable
fun SettingsScreen(
    onOpenAccount: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenPreviews: (() -> Unit)? = null,
) {
    // Related rows sit together in one rounded group; placeholder rows do nothing yet.
    val groups = listOf(
        listOf(Setting("Account", Icons.Filled.Person, MainColorPalette.blue, onOpenAccount)),
        listOf(
            Setting("Board & pieces", Icons.Filled.GridView, MainColorPalette.green) {},
            Setting("Sound", Icons.Filled.VolumeUp, MainColorPalette.orange) {},
            Setting("Notifications", Icons.Filled.Notifications, MainColorPalette.red) {},
            Setting("Language", Icons.Filled.Language, MainColorPalette.blue) {},
        ),
        listOfNotNull(
            Setting("About", Icons.Filled.Info, MainColorPalette.disabled, onOpenAbout),
            // The developer gallery is only offered when a handler is given (debug builds).
            onOpenPreviews?.let {
                Setting("Developer previews", Icons.Filled.Code, MainColorPalette.orange, it)
            },
        ),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background),
    ) {
        ScreenTitleBar(title = "More")
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            items(groups) { group -> SettingGroup(group) }
        }
    }
}

@Composable
private fun SettingGroup(rows: List<Setting>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MainColorPalette.subtleBlock),
    ) {
        rows.forEachIndexed { index, row ->
            SettingRow(label = row.label, icon = row.icon, tint = row.tint, onClick = row.onClick)
            if (index < rows.lastIndex) {
                // The separator starts at the label, not the edge, so the icons read as a column.
                Box(
                    Modifier
                        .padding(start = RowTextInset)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MainColorPalette.grey3),
                )
            }
        }
    }
}

/** Where a row's label starts: row padding + icon tile + the gap after it. */
private val RowTextInset = 16.dp + 30.dp + 14.dp

@Composable
private fun SettingRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit = {},
) {
    // Highlight on touch-down, not on release, so the row answers the finger immediately.
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) Color.White.copy(alpha = 0.07f) else Color.Transparent)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(tint),
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            style = AppTypography.heading3.copy(fontWeight = FontWeight.Normal),
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MainColorPalette.disabled,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
internal fun SettingsScreenPreview() {
    ChessTheme {
        SettingsScreen(onOpenPreviews = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun SettingRowPreview() {
    ChessTheme {
        Column(
            Modifier
                .padding(16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MainColorPalette.subtleBlock),
        ) {
            SettingRow(label = "Account", icon = Icons.Filled.Person, tint = MainColorPalette.blue)
        }
    }
}
