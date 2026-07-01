package dev.barrikeit.chess.ui.navigation

sealed class Screen(val route: String) {
    object AuthScreen : Screen(route = "authScreen")
    object MainScreen : Screen(route = "mainMenuScreen")
    object GameScreen : Screen(route = "gameScreen")
    object DevGameScreen : Screen(route = "devGameScreen")
    object AccountScreen : Screen(route = "accountScreen")
    object ServerStatusScreen : Screen(route = "serverStatusScreen")
}
