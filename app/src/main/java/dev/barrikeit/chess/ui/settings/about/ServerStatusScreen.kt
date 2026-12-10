package dev.barrikeit.chess.ui.settings.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.barrikeit.chess.api.info.ServerStatus
import dev.barrikeit.chess.api.info.VersionResponse
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** "About" page: live status of both backend servers via their public /version endpoints. */
@Composable
fun ServerStatusScreen(
    onBack: () -> Unit,
    viewModel: ServerStatusViewModel = hiltViewModel(),
) {
    StatusBar(color = MainColorPalette.grey3)
    val state = viewModel.uiState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background)
            .statusBarsPadding(),
    ) {
        ScreenTitleBar(
            title = "About",
            onBack = onBack,
            trailing = {
                IconButton(onClick = viewModel::refresh) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh",
                        tint = MainColorPalette.headings,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Server status", style = AppTypography.heading2)

            if (state.loading && state.servers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MainColorPalette.green)
                }
            } else {
                state.servers.forEach { ServerCard(it) }
            }
        }
    }
}

@Composable
private fun ServerCard(status: ServerStatus) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MainColorPalette.grey1, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(online = status.online)
            Spacer(Modifier.size(8.dp))
            Text(
                text = status.label,
                style = AppTypography.heading3,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (status.online) "ONLINE" else "OFFLINE",
                style = AppTypography.caption.copy(
                    color = if (status.online) MainColorPalette.green else MainColorPalette.red,
                ),
            )
        }

        Spacer(Modifier.height(8.dp))

        if (status.online) {
            val v = status.version
            DetailLine("Name", v?.name)
            DetailLine("Version", v?.version)
            DetailLine("Build", v?.build)
            DetailLine("Environment", v?.environment)
        } else {
            DetailLine("Error", status.error)
        }
        DetailLine("Endpoint", status.url)
    }
}

@Composable
private fun DetailLine(label: String, value: String?) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = AppTypography.descriptive,
            modifier = Modifier.size(width = 96.dp, height = 18.dp),
        )
        Text(text = value?.takeIf { it.isNotBlank() } ?: "—", style = AppTypography.descriptive)
    }
}

@Composable
private fun StatusDot(online: Boolean) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(if (online) MainColorPalette.green else MainColorPalette.red),
    )
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun ServerCardOnlinePreview() {
    ChessTheme {
        ServerCard(
            ServerStatus(
                label = "REST",
                url = "https://example.com/api",
                online = true,
                version = VersionResponse("chess-rest", "1.0.0", "42", "dev"),
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun ServerCardOfflinePreview() {
    ChessTheme {
        ServerCard(
            ServerStatus(
                label = "WebSocket",
                url = "wss://example.com/ws",
                online = false,
                error = "Connection refused"
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun StatusDotPreview() {
    ChessTheme {
        Row {
            StatusDot(online = true)
            Spacer(Modifier.size(8.dp))
            StatusDot(online = false)
        }
    }
}
