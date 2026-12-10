package dev.barrikeit.chess.ui.navigation

sealed class Screen(val route: String) {
    object AuthScreen : Screen(route = "authScreen")
    object MainScreen : Screen(route = "mainMenuScreen")
    object GameScreen : Screen(route = "gameScreen")
    object LocalGameScreen : Screen(route = "localGameScreen")
    object BotGameScreen : Screen(route = "botGameScreen")
    object AccountScreen : Screen(route = "accountScreen")
    object DevPreviewScreen : Screen(route = "devPreviewScreen")
    object ServerStatusScreen : Screen(route = "serverStatusScreen")
}
