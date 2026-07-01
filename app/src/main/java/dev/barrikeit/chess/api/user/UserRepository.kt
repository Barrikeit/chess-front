package dev.barrikeit.chess.api.user

import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.auth.TokenStore
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Loads the signed-in user's profile from the backend. */
@Singleton
class UserRepository @Inject constructor(
    private val api: UserApi,
    private val tokenStore: TokenStore,
) {
    /** Fetches the profile for the currently stored username. */
    suspend fun currentUser(): AuthResult<UserResponse> {
        val username = tokenStore.username
            ?: return AuthResult.Failure("No signed-in user")
        return try {
            val response = api.getUser(username)
            if (response.isSuccessful) {
                response.body()?.content
                    ?.let { AuthResult.Success(it) }
                    ?: AuthResult.Failure("Empty server response")
            } else {
                AuthResult.Failure(
                    when (response.code()) {
                        401, 403 -> "Session expired. Please sign in again."
                        404 -> "User not found."
                        else -> "Couldn't load profile (${response.code()})"
                    },
                )
            }
        } catch (e: IOException) {
            AuthResult.Failure("Can't reach the server. Check your connection.")
        } catch (e: Exception) {
            AuthResult.Failure(e.message ?: "Something went wrong")
        }
    }
}
