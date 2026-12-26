package dev.barrikeit.chess.ui.settings.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.auth.AuthRepository
import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.network.ErrorCode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    /** The account whose email is being verified: the verify step shows instead of the forms. */
    val verifying: String? = null,
    val code: String = "",
    /** Seconds until another code can be asked for. */
    val resendWait: Int = 0,
) {
    val submitEnabled: Boolean
        get() = !loading && username.isNotBlank() && password.isNotBlank() &&
                (mode == AuthMode.LOGIN || email.isNotBlank())

    val verifyEnabled: Boolean get() = !loading && code.length == CODE_LENGTH

    val resendEnabled: Boolean get() = !loading && resendWait == 0
}

private const val CODE_LENGTH = 6

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
    /** Survives Android ending the app while the user reads the email. Only the username goes here. */
    private val savedState: SavedStateHandle,
) : ViewModel() {

    var uiState by mutableStateOf(AuthUiState())
        private set

    private var resendJob: Job? = null

    /** The account the running wait is for. */
    private var lastCodeFor: String? = null

    init {
        savedState.get<String>(KEY_VERIFYING)?.let(::openVerify)
        if (repository.takeSessionExpired()) {
            uiState = uiState.copy(formError = "Your session has expired. Sign in again.")
        }
    }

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
     * A successful registration, or a login to an account that isn't verified yet, opens the
     * verify step instead.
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
                            if (result.code == ErrorCode.ACCOUNT_NOT_VERIFIED) {
                                openVerify(validated.username)
                                uiState = uiState.copy(formError = result.message)
                            } else {
                                uiState = uiState.copy(loading = false, formError = result.message)
                            }
                    }
                }

                AuthMode.REGISTER -> {
                    val result = repository.register(
                        validated.username, validated.email, validated.password,
                    )
                    when (result) {
                        is AuthResult.Success -> {
                            openVerify(validated.username)
                            startResendWait(validated.username)
                        }

                        is AuthResult.Failure ->
                            uiState = uiState.copy(loading = false, formError = result.message)
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- verify step

    /** Asks for the emailed code of [username]. The typed password and email are dropped here. */
    private fun openVerify(username: String) {
        savedState[KEY_VERIFYING] = username
        // A wait for someone else's code doesn't apply to this account.
        if (!username.equals(lastCodeFor, ignoreCase = true)) resendJob?.cancel()
        val wait = if (resendJob?.isActive == true) uiState.resendWait else 0
        uiState = AuthUiState(username = username, verifying = username, resendWait = wait)
    }

    fun onCodeChange(value: String) {
        uiState = uiState.copy(
            code = value.filter { it in '0'..'9' }.take(CODE_LENGTH),
            formError = null,
        )
    }

    /** Sends the code. Success leads back to the login form. */
    fun verify() {
        val username = uiState.verifying ?: return
        if (!uiState.verifyEnabled) return
        uiState = uiState.copy(loading = true, formError = null, info = null)
        viewModelScope.launch {
            when (val result = repository.verify(username, uiState.code)) {
                is AuthResult.Success -> {
                    leaveVerify()
                    uiState = uiState.copy(info = "Email verified. Sign in to start playing.")
                }

                is AuthResult.Failure ->
                    uiState = uiState.copy(loading = false, formError = result.message)
            }
        }
    }

    /** Asks for a new code, at most once a minute. */
    fun resendCode() {
        val username = uiState.verifying ?: return
        if (!uiState.resendEnabled) return
        uiState = uiState.copy(loading = true, formError = null, info = null)
        viewModelScope.launch {
            when (val result = repository.resendCode(username)) {
                is AuthResult.Success -> {
                    // The server doesn't say whether it sent one, so don't promise it.
                    uiState = uiState.copy(
                        loading = false,
                        code = "",
                        info = "Check your email. Only the newest code works.",
                    )
                    startResendWait(username)
                }

                is AuthResult.Failure ->
                    uiState = uiState.copy(loading = false, formError = result.message)
            }
        }
    }

    /** Back to the login form. Signing in to the unverified account opens the step again. */
    fun leaveVerify() {
        val username = uiState.verifying ?: return
        savedState.remove<String>(KEY_VERIFYING)
        uiState = AuthUiState(username = username, resendWait = uiState.resendWait)
    }

    private fun startResendWait(username: String) {
        lastCodeFor = username
        resendJob?.cancel()
        resendJob = viewModelScope.launch {
            for (seconds in RESEND_WAIT_SECONDS downTo 1) {
                uiState = uiState.copy(resendWait = seconds)
                delay(1_000)
            }
            uiState = uiState.copy(resendWait = 0)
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

    private companion object {
        const val KEY_VERIFYING = "verifying"
        const val RESEND_WAIT_SECONDS = 60
    }
}
