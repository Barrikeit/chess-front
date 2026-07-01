package dev.barrikeit.chess.api.auth

import dev.barrikeit.chess.api.network.BackendConfig
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Retrofit binding for the backend authentication endpoints (`/auth`).
 *
 * The `app-called-service` and `Authorization` headers are added globally by the OkHttp
 * interceptors (see NetworkModule), so individual calls only declare the headers unique to them
 * (e.g. `refresh-token` on refresh).
 */
interface AuthApi {

    /**
     * Registers a new user. On success the backend returns a verification token in
     * [ApiResponse.content]; the account must be verified (via email) before it can log in.
     */
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<String>>

    /** Authenticates a user and returns a JWT access/refresh token pair. */
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<JwtResponse>>

    /**
     * Exchanges the refresh token for a new access/refresh pair. The current (possibly expired)
     * access token is sent in the `Authorization` header by [AuthInterceptor]; the refresh token
     * is sent here in the backend's `refresh-token` header.
     */
    @POST("auth/refresh")
    suspend fun refresh(
        @Header(BackendConfig.HEADER_REFRESH_TOKEN) refreshToken: String,
    ): Response<ApiResponse<JwtResponse>>

    /** Revokes the current session (Authorization header added by the interceptor). */
    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<Unit>>

    /** Validates the current session and returns user info. */
    @POST("auth/check")
    suspend fun checkSession(): Response<ApiResponse<JwtResponse>>
}
