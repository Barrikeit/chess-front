package dev.barrikeit.chess.api.auth

import dev.barrikeit.chess.api.network.BackendConfig
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Retrofit binding for the backend authentication endpoints (`/auth`).
 *
 * These calls use their own HTTP client (see NetworkModule): it adds the `app-called-service`
 * header, but never an `Authorization` one, and never renews the session.
 */
interface AuthApi {

    /** Registers a new user. The backend emails a code that must be given to [verify] before login. */
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<Unit>

    /** Enables the account with the code from the email. */
    @POST("auth/verify")
    suspend fun verify(@Body body: VerifyRequest): Response<Unit>

    /** Emails a new code. Answers the same whether or not the account exists or needs one. */
    @POST("auth/verify/resend")
    suspend fun resendCode(@Body body: ResendCodeRequest): Response<Unit>

    /** Authenticates a user and returns a JWT access/refresh token pair. */
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<JwtResponse>>

    /** Exchanges the refresh token for a new access/refresh pair. The old pair stops working. */
    @POST("auth/refresh")
    suspend fun refresh(
        @Header(BackendConfig.HEADER_REFRESH_TOKEN) refreshToken: String,
    ): Response<ApiResponse<JwtResponse>>

    /** Revokes the session [refreshToken] belongs to. */
    @POST("auth/logout")
    suspend fun logout(
        @Header(BackendConfig.HEADER_REFRESH_TOKEN) refreshToken: String,
    ): Response<Unit>
}
