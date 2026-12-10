package dev.barrikeit.chess.ui.games

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Memory
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The three ways to start a game. Each has its own screen layout: online uses the networked game
 * screen, local (two people on one phone) has no opponent tag, and vs bot has one.
 */
enum class PlayMode(
    val label: String,
    val icon: ImageVector,
) {
    VS_ONLINE("Play online", Icons.Filled.Group),
    VS_LOCAL("Play locally", Icons.Filled.GridOn),
    VS_BOT("Play vs bot", Icons.Filled.Memory),
}
