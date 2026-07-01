package dev.barrikeit.chess.ui.games

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Memory
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The three ways to start a game. [vsDevScreen] is true for modes that run on the local
 * dev game screen; the online mode uses the networked game screen.
 */
enum class PlayMode(
    val label: String,
    val icon: ImageVector,
    val vsDevScreen: Boolean,
) {
    VS_ONLINE("Play online", Icons.Filled.Group, vsDevScreen = false),
    VS_LOCAL("Play locally", Icons.Filled.GridOn, vsDevScreen = true),
    VS_BOT("Play vs bot", Icons.Filled.Memory, vsDevScreen = true),
}
