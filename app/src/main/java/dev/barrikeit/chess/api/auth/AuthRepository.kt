package dev.barrikeit.chess.api.auth

import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of an auth call: either [Success] with a payload, or [Failure] with a message to show. */
sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class Failure(val message: String) : AuthResult<Nothing>
}

/**
 * Talks to the backend auth endpoints and persists tokens on a successful login.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
) {
    val isLoggedIn: Boolean get() = tokenStore.isLoggedIn
    val isGuest: Boolean get() = tokenStore.isGuest
    val username: String? get() = tokenStore.username

    /** Starts a local-only session with no backend account. */
    fun loginAsGuest() = tokenStore.setGuest()

    suspend fun login(username: String, password: String): AuthResult<Unit> =
        safeCall {
            val cleanUsername = username.trim()
            val response = api.login(LoginRequest(cleanUsername, password))
            val jwt = response.bodyOrThrow().content
                ?: return@safeCall AuthResult.Failure("Empty server response")
            tokenStore.save(jwt.token, jwt.refreshToken, cleanUsername)
            AuthResult.Success(Unit)
        }

    suspend fun register(username: String, email: String, password: String): AuthResult<Unit> =
        safeCall {
            api.register(RegisterRequest(username.trim(), email.trim(), password)).bodyOrThrow()
            AuthResult.Success(Unit)
        }

    /**
     * Exchanges the stored refresh token for a fresh access/refresh pair. The current access token
     * is attached automatically by [AuthInterceptor]; the refresh token goes in the `refresh-token`
     * header. On failure the caller should treat the session as expired and route to login.
     */
    suspend fun refresh(): AuthResult<Unit> =
        safeCall {
            val refresh = tokenStore.refreshToken
                ?: return@safeCall AuthResult.Failure("No refresh token")
            val jwt = api.refresh(refresh).bodyOrThrow().content
                ?: return@safeCall AuthResult.Failure("Empty server response")
            tokenStore.save(jwt.token, jwt.refreshToken)
            AuthResult.Success(Unit)
        }

    /**
     * Revokes the session on the server (best-effort for a real account) and always clears the
     * locally stored tokens / guest flag.
     */
    suspend fun logout(): AuthResult<Unit> =
        safeCall {
            if (!tokenStore.isGuest && !tokenStore.accessToken.isNullOrBlank()) {
                runCatching { api.logout() }
            }
            tokenStore.clear()
            AuthResult.Success(Unit)
        }

    private inline fun <T> safeCall(block: () -> AuthResult<T>): AuthResult<T> =
        try {
            block()
        } catch (e: HttpFailure) {
            AuthResult.Failure(e.message ?: "Request failed (${e.code})")
        } catch (e: IOException) {
            AuthResult.Failure("Can't reach the server. Check your connection.")
        } catch (e: Exception) {
            AuthResult.Failure(e.message ?: "Something went wrong")
        }

    /** Returns the parsed body, or throws [HttpFailure] carrying the backend's error message. */
    private fun <T> Response<ApiResponse<T>>.bodyOrThrow(): ApiResponse<T> {
        if (isSuccessful) {
            return body() ?: throw HttpFailure(code(), "Empty server response")
        }
        val serverMessage = errorBody()?.string()?.takeIf { it.isNotBlank() }
        throw HttpFailure(code(), serverMessage ?: defaultMessageFor(code()))
    }

    private fun defaultMessageFor(code: Int): String = when (code) {
        400 -> "Invalid details. Please check the form."
        401, 403 -> "Wrong username or password."
        409 -> "That username or email is already taken."
        else -> "Request failed ($code)"
    }

    private class HttpFailure(val code: Int, message: String) : Exception(message)
}
