package dev.barrikeit.chess.api.user

import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.auth.TokenStore
import dev.barrikeit.chess.api.network.ApiException
import dev.barrikeit.chess.api.network.apiCall
import dev.barrikeit.chess.api.network.content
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
        return apiCall {
            api.getUser(username).content()
                ?: throw ApiException(AuthResult.Failure("Empty server response"))
        }
    }
}
