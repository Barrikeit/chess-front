package dev.barrikeit.chess.ui.preview

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.common.BottomActionBarCollapsedPreview
import dev.barrikeit.chess.ui.common.BottomActionBarExpandedPreview
import dev.barrikeit.chess.ui.common.PrimaryButtonPreview
import dev.barrikeit.chess.ui.common.ProfileAvatarPreview
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.common.ScreenTitleBarMultiItemPreview
import dev.barrikeit.chess.ui.common.ScreenTitleBarPreview
import dev.barrikeit.chess.ui.common.SecondaryButtonPreview
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.common.TertiaryButtonPreview
import dev.barrikeit.chess.ui.games.BotGameBodyPreview
import dev.barrikeit.chess.ui.games.DrawOfferBarPreview
import dev.barrikeit.chess.ui.games.LocalGameBodyPreview
import dev.barrikeit.chess.ui.games.ResultPanelPreview
import dev.barrikeit.chess.ui.games.components.ActionItemPreview
import dev.barrikeit.chess.ui.games.components.BoardCheckmatePreview
import dev.barrikeit.chess.ui.games.components.BoardFlippedPreview
import dev.barrikeit.chess.ui.games.components.BoardMidGamePreview
import dev.barrikeit.chess.ui.games.components.CapturedRowFlippedPreview
import dev.barrikeit.chess.ui.games.components.CapturedRowPreview
import dev.barrikeit.chess.ui.games.components.CheckGlowPreview
import dev.barrikeit.chess.ui.games.components.GameActionBarPreview
import dev.barrikeit.chess.ui.games.components.GameControlsPreview
import dev.barrikeit.chess.ui.games.components.GameMoveRowEmptyPreview
import dev.barrikeit.chess.ui.games.components.GameMoveRowPreview
import dev.barrikeit.chess.ui.games.components.GameTopBarPreview
import dev.barrikeit.chess.ui.games.components.MoveBubbleContentPreview
import dev.barrikeit.chess.ui.games.components.MoveBubblePreview
import dev.barrikeit.chess.ui.games.components.MoveMarkerPreview
import dev.barrikeit.chess.ui.games.components.MovesPreview
import dev.barrikeit.chess.ui.games.components.PiecesPreview
import dev.barrikeit.chess.ui.games.components.PlayerStripMinimalPreview
import dev.barrikeit.chess.ui.games.components.PlayerStripRichPreview
import dev.barrikeit.chess.ui.games.components.PositionLabelPreview
import dev.barrikeit.chess.ui.games.components.PromotionDialogContentPreview
import dev.barrikeit.chess.ui.games.components.StepArrowPreview
import dev.barrikeit.chess.ui.games.components.TagChipPreview
import dev.barrikeit.chess.ui.games.components.TakenPiecesPreview
import dev.barrikeit.chess.ui.games.components.TileCoordinatesFlippedPreview
import dev.barrikeit.chess.ui.games.components.TileCoordinatesPreview
import dev.barrikeit.chess.ui.games.components.TileStatesPreview
import dev.barrikeit.chess.ui.games.components.TilesPreview
import dev.barrikeit.chess.ui.games.components.TimerBoxPreview
import dev.barrikeit.chess.ui.navigation.Screen
import dev.barrikeit.chess.ui.puzzles.FeedbackBubblePreview
import dev.barrikeit.chess.ui.puzzles.NavItemPreview
import dev.barrikeit.chess.ui.puzzles.PuzzleNavBarPreview
import dev.barrikeit.chess.ui.settings.SettingRowPreview
import dev.barrikeit.chess.ui.settings.about.ServerCardOfflinePreview
import dev.barrikeit.chess.ui.settings.about.ServerCardOnlinePreview
import dev.barrikeit.chess.ui.settings.about.StatusDotPreview
import dev.barrikeit.chess.ui.settings.account.AccountAvatarPreview
import dev.barrikeit.chess.ui.settings.account.AccountBlockPreview
import dev.barrikeit.chess.ui.settings.account.AccountErrorBlockPreview
import dev.barrikeit.chess.ui.settings.account.AccountGuestBlockPreview
import dev.barrikeit.chess.ui.settings.account.AccountInfoRowPreview
import dev.barrikeit.chess.ui.settings.account.AccountLoadingBlockPreview
import dev.barrikeit.chess.ui.settings.auth.ModeTogglePreview
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** One component shown on its own: [name] is the preview function it comes from. */
private class PreviewEntry(val name: String, val content: @Composable () -> Unit)

private class PreviewSection(val title: String, val entries: List<PreviewEntry>)

/** A screen that can be opened for real, from [Screen]. */
private class ScreenEntry(val label: String, val route: String)

private val screens = listOf(
    ScreenEntry("Online game", Screen.GameScreen.route),
    ScreenEntry("Local game (two players, one phone)", Screen.LocalGameScreen.route),
    ScreenEntry("Bot game", Screen.BotGameScreen.route),
    ScreenEntry("Account", Screen.AccountScreen.route),
    ScreenEntry("About / server status", Screen.ServerStatusScreen.route),
)

/*
 * Every entry calls the same `@Preview` function Android Studio shows, so the gallery and the IDE
 * always agree and each component's sample data lives next to the component.
 * ActionSheet is left out on purpose: it is a full-screen overlay and would cover the gallery.
 */
private val sections = listOf(
    PreviewSection(
        "Board: tiles and coordinates",
        listOf(
            PreviewEntry("Tiles: light and dark") { TilesPreview() },
            PreviewEntry("Tile states: last move, move dot, capture ring, check") { TileStatesPreview() },
            PreviewEntry("Coordinates on corner tiles (A1, H1, A8)") { TileCoordinatesPreview() },
            PreviewEntry("Coordinates, board flipped") { TileCoordinatesFlippedPreview() },
            PreviewEntry("Position labels") { PositionLabelPreview() },
            PreviewEntry("Move markers: dot, hovered dot, capture ring") { MoveMarkerPreview() },
            PreviewEntry("Check glow") { CheckGlowPreview() },
            PreviewEntry("Pieces") { PiecesPreview() },
        ),
    ),
    PreviewSection(
        "Board",
        listOf(
            PreviewEntry("Board: mid-game") { BoardMidGamePreview() },
            PreviewEntry("Board: flipped") { BoardFlippedPreview() },
            PreviewEntry("Board: checkmate") { BoardCheckmatePreview() },
            PreviewEntry("Promotion dialog") { PromotionDialogContentPreview() },
        ),
    ),
    PreviewSection(
        "Game parts",
        listOf(
            PreviewEntry("Top bar") { GameTopBarPreview() },
            PreviewEntry("Move list row") { GameMoveRowPreview() },
            PreviewEntry("Move list row, no moves yet") { GameMoveRowEmptyPreview() },
            PreviewEntry("Move list") { MovesPreview() },
            PreviewEntry("Step arrows") { StepArrowPreview() },
            PreviewEntry("Action bar") { GameActionBarPreview() },
            PreviewEntry("Action item") { ActionItemPreview() },
            PreviewEntry("Game controls (online)") { GameControlsPreview() },
            PreviewEntry("Captured row") { CapturedRowPreview() },
            PreviewEntry("Captured row, flipped") { CapturedRowFlippedPreview() },
            PreviewEntry("Captured pieces") { TakenPiecesPreview() },
            PreviewEntry("Player strip: minimal") { PlayerStripMinimalPreview() },
            PreviewEntry("Player strip: rich") { PlayerStripRichPreview() },
            PreviewEntry("Move bubble") { MoveBubbleContentPreview() },
            PreviewEntry("Move bubble (live, hides after 2.5 s)") { MoveBubblePreview() },
            PreviewEntry("Tag chip") { TagChipPreview() },
            PreviewEntry("Timer box") { TimerBoxPreview() },
        ),
    ),
    PreviewSection(
        "Local game: the parts",
        listOf(PreviewEntry("Between the bars") { LocalGameBodyPreview() }),
    ),
    PreviewSection(
        "Bot game: the parts",
        listOf(PreviewEntry("Between the bars") { BotGameBodyPreview() }),
    ),
    PreviewSection(
        "Puzzles",
        listOf(
            PreviewEntry("Feedback bubble") { FeedbackBubblePreview() },
            PreviewEntry("Puzzle nav bar") { PuzzleNavBarPreview() },
            PreviewEntry("Nav item") { NavItemPreview() },
        ),
    ),
    PreviewSection(
        "Online game",
        listOf(
            PreviewEntry("Result panel") { ResultPanelPreview() },
            PreviewEntry("Draw offer bar") { DrawOfferBarPreview() },
        ),
    ),
    PreviewSection(
        "Common",
        listOf(
            PreviewEntry("Primary button") { PrimaryButtonPreview() },
            PreviewEntry("Secondary button") { SecondaryButtonPreview() },
            PreviewEntry("Tertiary button") { TertiaryButtonPreview() },
            PreviewEntry("Screen title bar") { ScreenTitleBarPreview() },
            PreviewEntry("Screen title bar with leading and trailing items") { ScreenTitleBarMultiItemPreview() },
            PreviewEntry("Profile avatar") { ProfileAvatarPreview() },
            PreviewEntry("Bottom action bar: collapsed") { BottomActionBarCollapsedPreview() },
            PreviewEntry("Bottom action bar: expanded") { BottomActionBarExpandedPreview() },
        ),
    ),
    PreviewSection(
        "Settings and account",
        listOf(
            PreviewEntry("Setting row") { SettingRowPreview() },
            PreviewEntry("Sign in / sign up toggle") { ModeTogglePreview() },
            PreviewEntry("Account: guest") { AccountGuestBlockPreview() },
            PreviewEntry("Account: signed in") { AccountBlockPreview() },
            PreviewEntry("Account: error") { AccountErrorBlockPreview() },
            PreviewEntry("Account: loading") { AccountLoadingBlockPreview() },
            PreviewEntry("Account: info rows") { AccountInfoRowPreview() },
            PreviewEntry("Account: avatar") { AccountAvatarPreview() },
            PreviewEntry("Server card: online") { ServerCardOnlinePreview() },
            PreviewEntry("Server card: offline") { ServerCardOfflinePreview() },
            PreviewEntry("Status dots") { StatusDotPreview() },
        ),
    ),
)

/** True in a debuggable build: the gallery is a development tool and isn't offered in release. */
@Composable
fun rememberIsDebuggable(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
}

/**
 * Developer gallery. Every screen can be opened for real, and every component is shown on its own
 * with sample data, so the whole UI can be reviewed on a device without playing a game.
 */
@Composable
fun DevPreviewScreen(
    onBack: () -> Unit,
    onOpenScreen: (route: String) -> Unit,
) {
    StatusBar(color = MainColorPalette.grey3)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background)
            .statusBarsPadding(),
    ) {
        ScreenTitleBar(title = "Previews", onBack = onBack)
        LazyColumn(
            modifier = Modifier.navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("Screens") }
            items(screens) { screen -> ScreenRow(screen.label) { onOpenScreen(screen.route) } }
            sections.forEach { section ->
                item { SectionHeader(section.title) }
                items(section.entries) { entry -> PreviewCard(entry) }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = AppTypography.heading3,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun ScreenRow(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = AppTypography.bodyHeading,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MainColorPalette.subtleBlock)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

@Composable
private fun PreviewCard(entry: PreviewEntry) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = entry.name, style = AppTypography.caption)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, MainColorPalette.subtleBlock, RoundedCornerShape(12.dp))
                .padding(12.dp),
        ) {
            entry.content()
        }
    }
}
