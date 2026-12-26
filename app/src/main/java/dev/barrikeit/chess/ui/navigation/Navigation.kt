package dev.barrikeit.chess.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.IntOffset
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import dev.barrikeit.chess.ui.games.BotGameScreen
import dev.barrikeit.chess.ui.games.GameScreen
import dev.barrikeit.chess.ui.games.GameScreenViewModel
import dev.barrikeit.chess.ui.games.LocalGameScreen
import dev.barrikeit.chess.ui.games.online.OnlineGameViewModel
import dev.barrikeit.chess.ui.main.ActiveGameViewModel
import dev.barrikeit.chess.ui.main.MainScreen
import dev.barrikeit.chess.ui.preview.DevPreviewScreen
import dev.barrikeit.chess.ui.preview.rememberIsDebuggable
import dev.barrikeit.chess.ui.settings.about.ServerStatusScreen
import dev.barrikeit.chess.ui.settings.account.AccountScreen
import dev.barrikeit.chess.ui.settings.auth.AuthScreen
import kotlinx.coroutines.flow.StateFlow

/** Critically damped: a screen change is a tap, not a throw, so nothing overshoots. */
private val ScreenSpring = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold,
)

/** True once this screen has finished sliding in and has not started sliding out. */
@Composable
private fun AnimatedContentScope.isSettled(): Boolean =
    transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible

private fun AnimatedContentTransitionScope<NavBackStackEntry>.isAuthSwitch(): Boolean =
    initialState.destination.route == Screen.AuthScreen.route ||
            targetState.destination.route == Screen.AuthScreen.route

@Composable
fun Navigation(
    navController: NavHostController,
    startLoggedIn: Boolean = false,
    sessionExpired: StateFlow<Boolean>,
) {
    NavHost(
        navController = navController,
        // The session is resolved during the splash, so start straight on the right screen.
        startDestination = if (startLoggedIn) Screen.MainScreen.route else Screen.AuthScreen.route,
        // A screen enters from where it was opened and leaves the same way. The screen underneath
        // only drifts a little (a quarter of the width) so the new one reads as sitting on top.
        // Signing in or out is a change of context rather than going deeper, so it cross-fades.
        enterTransition = {
            if (isAuthSwitch()) fadeIn(tween(250))
            else slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                ScreenSpring
            )
        },
        exitTransition = {
            if (isAuthSwitch()) fadeOut(tween(150))
            else slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                ScreenSpring,
                targetOffset = { it / 4 }) +
                    fadeOut(tween(200))
        },
        popEnterTransition = {
            if (isAuthSwitch()) fadeIn(tween(250))
            else slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                ScreenSpring,
                initialOffset = { it / 4 }) +
                    fadeIn(tween(200))
        },
        popExitTransition = {
            if (isAuthSwitch()) fadeOut(tween(150))
            else slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                ScreenSpring
            )
        },
    ) {
        composable(
            route = Screen.AuthScreen.route,
        ) {
            AuthScreen(
                onAuthenticated = {
                    navController.navigate(Screen.MainScreen.route) {
                        // Clear the auth screen from the back stack after a successful sign in.
                        popUpTo(Screen.AuthScreen.route) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Screen.MainScreen.route,
        ) {
            // Asked again every time Home comes back to the front: the game may have ended since.
            val activeGame: ActiveGameViewModel = hiltViewModel()
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) activeGame.refresh()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            MainScreen(
                hasActiveGame = activeGame.hasActiveGame,
                onPlay = { navController.navigate(Screen.GameScreen.route) },
                onOpenLocalGame = { navController.navigate(Screen.LocalGameScreen.route) },
                onOpenBotGame = { navController.navigate(Screen.BotGameScreen.route) },
                onOpenAccount = { navController.navigate(Screen.AccountScreen.route) },
                onOpenAbout = { navController.navigate(Screen.ServerStatusScreen.route) },
                onOpenPreviews = if (rememberIsDebuggable()) {
                    { navController.navigate(Screen.DevPreviewScreen.route) }
                } else null,
            )
        }
        composable(
            route = Screen.AccountScreen.route,
        ) {
            AccountScreen(
                onBack = { navController.popBackStack() },
                onSignedOut = {
                    navController.navigate(Screen.AuthScreen.route) {
                        popUpTo(Screen.MainScreen.route) { inclusive = true }
                    }
                },
            )
        }
        composable(
            route = Screen.DevPreviewScreen.route,
        ) {
            DevPreviewScreen(
                onBack = { navController.popBackStack() },
                onOpenScreen = { navController.navigate(it) },
            )
        }
        composable(
            route = Screen.ServerStatusScreen.route,
        ) {
            ServerStatusScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.GameScreen.route,
        ) {
            val viewModel: OnlineGameViewModel = hiltViewModel()
            GameScreen(
                viewModel = viewModel,
                transitionSettled = isSettled(),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Screen.LocalGameScreen.route,
        ) {
            val viewModel: GameScreenViewModel = hiltViewModel()
            LocalGameScreen(
                viewModel = viewModel,
                transitionSettled = isSettled(),
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Screen.BotGameScreen.route,
        ) {
            val viewModel: GameScreenViewModel = hiltViewModel()
            BotGameScreen(
                viewModel = viewModel,
                transitionSettled = isSettled(),
                onBack = { navController.popBackStack() },
            )
        }
    }

    // After the NavHost, which has to set the graph first. The login screen says what happened.
    val expired by sessionExpired.collectAsStateWithLifecycle()
    LaunchedEffect(expired) {
        if (expired) {
            navController.navigate(Screen.AuthScreen.route) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
}
