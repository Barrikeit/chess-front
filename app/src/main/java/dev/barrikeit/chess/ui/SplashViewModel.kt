package dev.barrikeit.chess.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.auth.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** Where the app should start once the splash has finished resolving the session. */
sealed interface StartState {
    /** Still checking — keep the splash screen visible. */
    object Loading : StartState

    /** Resolved: [loggedIn] tells navigation whether to skip the auth screen. */
    data class Ready(val loggedIn: Boolean) : StartState
}

/**
 * Decides the app's start destination while the system splash screen is held on screen.
 *
 * Reading the stored session is near-instant, so we optionally add a small minimum display
 * time to avoid a jarring flash and give the splash a moment to be seen.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    repository: AuthRepository,
) : ViewModel() {

    private val _startState = MutableStateFlow<StartState>(StartState.Loading)
    val startState: StateFlow<StartState> = _startState.asStateFlow()

    /** The server ended the session: whatever is on screen must give way to the login screen. */
    val sessionExpired: StateFlow<Boolean> = repository.sessionExpired

    init {
        viewModelScope.launch {
            val loggedIn = repository.isLoggedIn
            delay(MIN_SPLASH_MILLIS.milliseconds)
            _startState.value = StartState.Ready(loggedIn)
        }
    }

    private companion object {
        const val MIN_SPLASH_MILLIS = 0L
    }
}
