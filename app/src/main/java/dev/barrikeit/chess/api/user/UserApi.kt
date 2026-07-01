package dev.barrikeit.chess.api.user

import dev.barrikeit.chess.api.auth.ApiResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

/** Retrofit binding for the user CRUD endpoints (`/users`). Requires a Bearer token. */
interface UserApi {

    /** Returns the profile for the given username (backend `GET /users/{username}`). */
    @GET("users/{username}")
    suspend fun getUser(@Path("username") username: String): Response<ApiResponse<UserResponse>>
}

/** Subset of the backend `UserDto` shown on the account page. */
data class UserResponse(
    val id: String? = null,
    val username: String? = null,
    val name: String? = null,
    val surname1: String? = null,
    val surname2: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val roles: List<RoleResponse>? = null,
)

/** Backend `RoleDto`. */
data class RoleResponse(
    val code: String? = null,
    val name: String? = null,
)
