package dev.barrikeit.chess.api.auth

import dev.barrikeit.chess.api.network.ApiException
import dev.barrikeit.chess.api.network.RenewalException
import dev.barrikeit.chess.api.network.apiCall
import dev.barrikeit.chess.api.network.content
import dev.barrikeit.chess.api.network.orThrow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Outcome of an auth call: either [Success] with a payload, or [Failure] with a message to show and
 * the backend's error `code`, if it gave one, to decide what to do.
 */
sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class Failure(val message: String, val code: String? = null) : AuthResult<Nothing>
}

/**
 * Talks to the backend auth endpoints and owns the session: it stores the tokens on a successful
 * login, renews them when they expire, and clears them when the session ends.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val renewLock = Mutex()
    private val sessionEndActions = CopyOnWriteArrayList<() -> Unit>()

    val isLoggedIn: Boolean get() = tokenStore.isLoggedIn
    val isGuest: Boolean get() = tokenStore.isGuest
    val username: String? get() = tokenStore.username

    private val _sessionExpired = MutableStateFlow(false)

    /** True from the moment the server ends the session until the login screen has said so. */
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    /** Whether to tell the user their session expired. True only once per expiry. */
    fun takeSessionExpired(): Boolean = _sessionExpired.compareAndSet(expect = true, update = false)

    /** Runs [action] whenever a session ends, by signing out or by expiring. */
    fun onSessionEnd(action: () -> Unit) {
        sessionEndActions += action
    }

    /** Starts a local-only session with no backend account. */
    fun loginAsGuest() = tokenStore.setGuest()

    suspend fun login(username: String, password: String): AuthResult<Unit> = apiCall {
        val cleanUsername = username.trim()
        val (access, refresh) = api.login(LoginRequest(cleanUsername, password)).content().tokens()
        tokenStore.save(access, refresh, cleanUsername)
    }

    suspend fun register(username: String, email: String, password: String): AuthResult<Unit> = apiCall {
        api.register(RegisterRequest(username.trim(), email.trim(), password)).orThrow()
    }

    /** Enables a new account with the code it was sent by email. */
    suspend fun verify(username: String, code: String): AuthResult<Unit> = apiCall {
        api.verify(VerifyRequest(username, code)).orThrow()
    }

    /** Asks for a new code. The server sends at most one a minute and doesn't say if it did. */
    suspend fun resendCode(username: String): AuthResult<Unit> = apiCall {
        api.resendCode(ResendCodeRequest(username)).orThrow()
    }

    /**
     * Returns an access token to use instead of [rejected], which the server refused. Calls refused
     * at the same moment wait here for one refresh and share its result. Returns null if there is
     * nothing to retry with: the session is over, or [rejected] belonged to an earlier one.
     *
     * @throws IOException if the server couldn't be asked. The user stays signed in.
     */
    // Not cancellable: the server drops the old pair as it answers, so losing the answer would end
    // the session.
    suspend fun renew(rejected: String): String? = withContext(NonCancellable) {
        renewLock.withLock {
            tokenStore.replacementFor(rejected)?.let { return@withLock it }
            if (tokenStore.accessToken != rejected) return@withLock null
            val oldRefresh = tokenStore.refreshToken.orEmpty()

            val response = try {
                api.refresh(oldRefresh)
            } catch (e: IOException) {
                throw e
            } catch (e: Exception) {
                throw RenewalException(UNREADABLE)
            }
            if (response.code() == 401) {
                if (tokenStore.clearIf(rejected)) {
                    sessionEndActions.forEach { it() }
                    _sessionExpired.value = true
                }
                return@withLock null
            }
            val (access, refresh) = try {
                response.content().tokens()
            } catch (e: ApiException) {
                throw RenewalException(e.failure.message)
            }
            if (tokenStore.replace(rejected, access, refresh)) {
                access
            } else {
                // Signed out while we waited: the new pair must not outlive the session.
                revoke(refresh)
                null
            }
        }
    }

    /**
     * Ends the session here at once, and on the server as soon as it can be reached. Guests have
     * nothing to end on the server.
     */
    fun logout() {
        val refresh = tokenStore.refreshToken
        tokenStore.clear()
        sessionEndActions.forEach { it() }
        if (!refresh.isNullOrBlank()) revoke(refresh)
    }

    private fun revoke(refreshToken: String) {
        scope.launch { apiCall { api.logout(refreshToken) } }
    }

    private fun JwtResponse?.tokens(): Pair<String, String> {
        val access = this?.token
        val refresh = this?.refreshToken
        if (access.isNullOrBlank() || refresh.isNullOrBlank()) {
            throw ApiException(AuthResult.Failure(UNREADABLE))
        }
        return access to refresh
    }

    private companion object {
        const val UNREADABLE = "The server sent an answer the app can't read. Try again."
    }
}
