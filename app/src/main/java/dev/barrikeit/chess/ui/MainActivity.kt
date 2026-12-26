package dev.barrikeit.chess.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import dev.barrikeit.chess.ui.navigation.Navigation
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.ComposeAppColorScheme
import timber.log.Timber

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val splashViewModel: SplashViewModel by viewModels()

    /**
     * Becomes true only once the real UI is on screen: theme resolved, auth state loaded, and
     * the destination has composed its first frame. The splash is kept up until then.
     */
    private var uiReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install the splash screen before super.onCreate so it owns the launch window.
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Timber.tag("Chess").d("View Created")

        // Keep the splash visible until Compose has actually drawn the first real screen.
        splashScreen.setKeepOnScreenCondition { !uiReady }

        setContent {
            val startState by splashViewModel.startState.collectAsStateWithLifecycle()
            ChessTheme(
                colorScheme = ComposeAppColorScheme.Standard,
            ) {
                // Only build navigation once the session is resolved, so the auth screen
                // never flashes for an already-logged-in user.
                (startState as? StartState.Ready)?.let { ready ->
                    val navController = rememberNavController()
                    Navigation(
                        navController = navController,
                        startLoggedIn = ready.loggedIn,
                        sessionExpired = splashViewModel.sessionExpired,
                    )
                    // First composition of the real content is done — release the splash.
                    LaunchedEffect(Unit) { uiReady = true }
                }
            }
        }
    }
}