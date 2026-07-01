package dev.barrikeit.chess.ui.settings.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.auth.AuthRepository
import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.user.UserRepository
import dev.barrikeit.chess.api.user.UserResponse
import javax.inject.Inject
import kotlinx.coroutines.launch

data class AccountUiState(
    val loading: Boolean = false,
    val isGuest: Boolean = false,
    val user: UserResponse? = null,
    val error: String? = null,
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    var uiState by mutableStateOf(AccountUiState())
        private set

    init {
        load()
    }

    fun load() {
        if (authRepository.isGuest || authRepository.username == null) {
            uiState = AccountUiState(isGuest = true)
            return
        }
        uiState = uiState.copy(loading = true, error = null)
        viewModelScope.launch {
            uiState = when (val result = userRepository.currentUser()) {
                is AuthResult.Success -> uiState.copy(loading = false, user = result.data)
                is AuthResult.Failure -> uiState.copy(loading = false, error = result.message)
            }
        }
    }

    /** Signs out (revokes the session server-side when possible) then invokes [onSignedOut]. */
    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onSignedOut()
        }
    }
}
