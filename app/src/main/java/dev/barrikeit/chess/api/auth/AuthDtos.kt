package dev.barrikeit.chess.api.auth

/**
 * Request/response payloads for the backend `/auth` endpoints.
 *
 * The backend wraps every response in a generic envelope (see `Response<T>` in
 * generic-rest): the useful payload lives under [ApiResponse.content], with an
 * optional human-readable [ApiResponse.message].
 */

/** Body for `POST /auth/login`. Mirrors the backend `LoginDto`. */
data class LoginRequest(
    val username: String,
    val password: String,
)

/** Body for `POST /auth/register`. Mirrors the backend `RegisterDto`. */
data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
)

/** Body for `POST /auth/verify`: the 6-digit [code] from the email. */
data class VerifyRequest(
    val username: String,
    val code: String,
)

/** Body for `POST /auth/verify/resend`. */
data class ResendCodeRequest(
    val username: String,
)

/** Backend response envelope. */
data class ApiResponse<T>(
    val status: String? = null,
    val message: String? = null,
    val requestId: String? = null,
    val content: T? = null,
)

/** Payload of a successful `POST /auth/login` (the backend `JwtDto`). */
data class JwtResponse(
    val token: String? = null,
    val refreshToken: String? = null,
    val expireAt: String? = null,
    val expireRefreshAt: String? = null,
)
