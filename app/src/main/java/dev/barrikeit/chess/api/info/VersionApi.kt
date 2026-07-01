package dev.barrikeit.chess.api.info

import dev.barrikeit.chess.api.auth.ApiResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Url

/**
 * Retrofit binding for the public `/version` endpoint. Each backend module exposes its own, so the
 * absolute URL is passed per call via [Url] rather than relying on the REST base URL.
 */
interface VersionApi {

    @GET
    suspend fun version(@Url url: String): Response<ApiResponse<VersionResponse>>
}

/** Backend `VersionDto`. */
data class VersionResponse(
    val name: String? = null,
    val version: String? = null,
    val build: String? = null,
    val environment: String? = null,
)
