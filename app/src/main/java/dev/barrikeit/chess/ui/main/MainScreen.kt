package dev.barrikeit.chess.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.ActionOption
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.BottomActionBar
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.games.GamesScreen
import dev.barrikeit.chess.ui.games.PlayMode
import dev.barrikeit.chess.ui.puzzles.PUZZLE_COUNT
import dev.barrikeit.chess.ui.puzzles.PuzzlesScreen
import dev.barrikeit.chess.ui.settings.SettingsScreen
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
    /** Drawn while the tab is not selected: outline to filled is how the selection reads. */
    val outlinedIcon: ImageVector,
    val accent: AppAccent,
) {
    GAMES("Home", Icons.Filled.Home, Icons.Outlined.Home, AppAccent.PLAY),
    PUZZLES("Puzzles", Icons.Filled.Extension, Icons.Outlined.Extension, AppAccent.PUZZLE),
    SETTINGS("More", Icons.Filled.MoreHoriz, Icons.Filled.MoreHoriz, AppAccent.LESSON),
}

/** The post-login shell: bottom-nav host switching between the Games/Puzzles/Settings sections. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onPlay: () -> Unit,
    hasActiveGame: Boolean = false,
    onOpenLocalGame: () -> Unit = {},
    onOpenBotGame: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenPreviews: (() -> Unit)? = null,
) {
    // OS status/navigation bars match the in-app navigation bar color.
    StatusBar(color = MainColorPalette.grey3)

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.GAMES) }
    // Games: the chosen play mode (the user presses Play to start it).
    var selectedMode by rememberSaveable { mutableStateOf(PlayMode.VS_ONLINE) }
    // Puzzles: which puzzle is open (null = grid). Hoisted so the bottom action bar can start one.
    var selectedPuzzleId by rememberSaveable { mutableStateOf<Int?>(null) }

    // While a puzzle is open it has its own controls, so hide the whole bottom bar.
    val puzzleSolving = selectedTab == MainTab.PUZZLES && selectedPuzzleId != null

    // One game at a time: with one under way every way to play leads back to it.
    val startGame: (PlayMode) -> Unit = { mode ->
        when {
            hasActiveGame || mode == PlayMode.VS_ONLINE -> onPlay()
            mode == PlayMode.VS_LOCAL -> onOpenLocalGame()
            else -> onOpenBotGame()
        }
    }

    Scaffold(
        containerColor = MainColorPalette.background,
        bottomBar = {
            if (!puzzleSolving) {
                Column {
                    // Contextual action bar sitting directly above the navbar.
                    when (selectedTab) {
                        MainTab.GAMES -> BottomActionBar(
                            triggerIcon = selectedMode.icon,
                            primaryText = if (hasActiveGame) stringResource(R.string.home_resume_game) else "Play",
                            primaryAccent = AppAccent.PLAY,
                            onPrimaryClick = { startGame(selectedMode) },
                            // Games: options only change the selection; Play starts it. A game
                            // under way leaves nothing to choose.
                            options = if (hasActiveGame) emptyList() else PlayMode.values().map { mode ->
                                ActionOption(mode.label, mode.icon) { selectedMode = mode }
                            },
                        )

                        MainTab.PUZZLES -> BottomActionBar(
                            triggerIcon = Icons.Filled.List,
                            primaryText = "Solve problems",
                            primaryAccent = AppAccent.PUZZLE,
                            onPrimaryClick = { selectedPuzzleId = 1 },
                            // Puzzles: each option navigates somewhere different.
                            options = listOf(
                                ActionOption("Daily puzzle", Icons.Filled.Today) {
                                    selectedPuzzleId = 1
                                },
                                ActionOption("Puzzle rush", Icons.Filled.Whatshot) {
                                    selectedPuzzleId = (1..PUZZLE_COUNT).random()
                                },
                                ActionOption("Puzzle battle", Icons.Filled.Shield) { onPlay() },
                                ActionOption("Custom", Icons.Filled.Tune) {
                                    if (hasActiveGame) onPlay() else onOpenLocalGame()
                                },
                            ),
                        )

                        MainTab.SETTINGS -> Unit
                    }
                    // A hairline on the top edge separates the bar from the content without a heavy
                    // block of colour.
                    NavigationBar(
                        containerColor = MainColorPalette.grey3,
                        modifier = Modifier.drawBehind {
                            drawLine(
                                color = MainColorPalette.grey1,
                                start = Offset.Zero,
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx(),
                            )
                        },
                    ) {
                        MainTab.values().forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = {
                                    if (tab == MainTab.GAMES) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_pawn_white),
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    } else {
                                        Icon(
                                            if (selectedTab == tab) tab.icon else tab.outlinedIcon,
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                // Unspecified colour: the item decides it (tinted when selected).
                                label = { Text(tab.label, style = AppTypography.caption.copy(color = Color.Unspecified)) },
                                colors = NavigationBarItemDefaults.colors(
                                    // No pill behind the selection: the tab is simply tinted with
                                    // its own accent, green (Games), orange (Puzzles), blue (More).
                                    selectedIconColor = tab.accent.face,
                                    selectedTextColor = tab.accent.face,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = MainColorPalette.text.copy(alpha = 0.6f),
                                    unselectedTextColor = MainColorPalette.text.copy(alpha = 0.6f),
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val openAccount = { selectedTab = MainTab.SETTINGS }
            // Switching tabs cross-fades: the sections are siblings, so nothing should slide.
            Crossfade(targetState = selectedTab, animationSpec = tween(150), label = "tab") { tab ->
            when (tab) {
                MainTab.GAMES -> GamesScreen(onAccount = openAccount)
                MainTab.PUZZLES -> PuzzlesScreen(
                    selectedPuzzleId = selectedPuzzleId,
                    onSelectPuzzle = { selectedPuzzleId = it },
                    onAccount = openAccount,
                )

                MainTab.SETTINGS -> SettingsScreen(
                    onOpenAccount = onOpenAccount,
                    onOpenAbout = onOpenAbout,
                    onOpenPreviews = onOpenPreviews,
                )
            }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
internal fun MainScreenPreview() {
    ChessTheme {
        MainScreen(onPlay = {})
    }
}
