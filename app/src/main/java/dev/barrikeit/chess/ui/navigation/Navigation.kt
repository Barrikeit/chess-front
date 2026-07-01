package dev.barrikeit.chess.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import dev.barrikeit.chess.ui.settings.account.AccountScreen
import dev.barrikeit.chess.ui.settings.auth.AuthScreen
import dev.barrikeit.chess.ui.games.DevGameScreen
import dev.barrikeit.chess.ui.games.GameScreen
import dev.barrikeit.chess.ui.games.GameScreenViewModel
import dev.barrikeit.chess.ui.settings.about.ServerStatusScreen
import dev.barrikeit.chess.ui.main.MainScreen

@Composable
fun Navigation(
    navController: NavHostController,
    startLoggedIn: Boolean = false,
) {
    NavHost(
        navController = navController,
        // The session is resolved during the splash, so start straight on the right screen.
        startDestination = if (startLoggedIn) Screen.MainScreen.route else Screen.AuthScreen.route,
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
            MainScreen(
                onPlay = { navController.navigate(Screen.GameScreen.route) },
                onOpenDevGame = { navController.navigate(Screen.DevGameScreen.route) },
                onOpenAccount = { navController.navigate(Screen.AccountScreen.route) },
                onOpenAbout = { navController.navigate(Screen.ServerStatusScreen.route) },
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
            route = Screen.ServerStatusScreen.route,
        ) {
            ServerStatusScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.GameScreen.route,
        ) {
            val viewModel: GameScreenViewModel = hiltViewModel()
            GameScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = Screen.DevGameScreen.route,
        ) {
            val viewModel: GameScreenViewModel = hiltViewModel()
            DevGameScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
