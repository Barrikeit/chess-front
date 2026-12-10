package dev.barrikeit.chess.ui.settings.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.auth.AuthRepository
import dev.barrikeit.chess.api.auth.AuthResult
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Which form the auth screen is currently showing. */
enum class AuthMode { LOGIN, REGISTER }

/** Immutable snapshot the [AuthScreen] renders from. */
data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val usernameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val formError: String? = null,
    val info: String? = null,
    val loading: Boolean = false,
) {
    val submitEnabled: Boolean
        get() = !loading && username.isNotBlank() && password.isNotBlank() &&
                (mode == AuthMode.LOGIN || email.isNotBlank())
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    var uiState by mutableStateOf(AuthUiState())
        private set

    /** True if a valid session token is already stored, so we can skip straight to the app. */
    val alreadyLoggedIn: Boolean get() = repository.isLoggedIn

    fun onUsernameChange(value: String) {
        uiState = uiState.copy(username = value, usernameError = null, formError = null)
    }

    fun onEmailChange(value: String) {
        uiState = uiState.copy(email = value, emailError = null, formError = null)
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(password = value, passwordError = null, formError = null)
    }

    /** Continues without an account, then proceeds straight into the app. */
    fun continueAsGuest(onAuthenticated: () -> Unit) {
        if (uiState.loading) return
        repository.loginAsGuest()
        onAuthenticated()
    }

    fun switchMode(mode: AuthMode) {
        if (mode == uiState.mode) return
        // Keep username/email typed so far; reset errors and transient messages.
        uiState = uiState.copy(
            mode = mode,
            usernameError = null,
            emailError = null,
            passwordError = null,
            formError = null,
            info = null,
        )
    }

    /**
     * Validates and submits the current form. On a successful login [onAuthenticated] is invoked.
     * A successful registration stays on the screen and switches to the login form with a hint
     * (the backend requires email verification before first login).
     */
    fun submit(onAuthenticated: () -> Unit) {
        if (uiState.loading) return
        val validated = validate() ?: return
        uiState = uiState.copy(loading = true, formError = null, info = null)

        viewModelScope.launch {
            when (validated.mode) {
                AuthMode.LOGIN -> {
                    when (val result = repository.login(validated.username, validated.password)) {
                        is AuthResult.Success -> {
                            uiState = uiState.copy(loading = false)
                            onAuthenticated()
                        }

                        is AuthResult.Failure ->
                            uiState = uiState.copy(loading = false, formError = result.message)
                    }
                }

                AuthMode.REGISTER -> {
                    val result = repository.register(
                        validated.username, validated.email, validated.password,
                    )
                    uiState = when (result) {
                        is AuthResult.Success -> AuthUiState(
                            mode = AuthMode.LOGIN,
                            username = validated.username,
                            info = "Account created. Check your email to verify, then sign in.",
                        )

                        is AuthResult.Failure ->
                            uiState.copy(loading = false, formError = result.message)
                    }
                }
            }
        }
    }

    /** Runs field validation, updating field errors. Returns the state to submit, or null if invalid. */
    private fun validate(): AuthUiState? {
        val isRegister = uiState.mode == AuthMode.REGISTER
        val usernameError = AuthValidation.usernameError(uiState.username)
        val emailError = if (isRegister) AuthValidation.emailError(uiState.email) else null
        val passwordError = if (isRegister) {
            AuthValidation.passwordPolicy(uiState.password)
        } else {
            AuthValidation.passwordRequired(uiState.password)
        }

        uiState = uiState.copy(
            usernameError = usernameError,
            emailError = emailError,
            passwordError = passwordError,
        )
        val valid = usernameError == null && emailError == null && passwordError == null
        return if (valid) uiState else null
    }
}
