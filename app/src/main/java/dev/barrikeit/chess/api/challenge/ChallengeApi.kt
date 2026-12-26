package dev.barrikeit.chess.api.challenge

import dev.barrikeit.chess.api.auth.ApiResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit binding for the open-seek endpoints (`/challenges`). A seek is "I want a game with this
 * time control"; whoever accepts it (over the WebSocket) starts the game. Needs a Bearer token.
 */
interface ChallengeApi {

    /** Open seeks from other players, newest first. [category] is BULLET, BLITZ, RAPID or CLASSICAL. */
    @GET("challenges")
    suspend fun findOpen(
        @Query("category") category: String? = null,
    ): Response<ApiResponse<List<ChallengeResponse>>>

    /** My own open seeks, plus direct challenges sent to me. */
    @GET("challenges/mine")
    suspend fun findMine(): Response<ApiResponse<List<ChallengeResponse>>>

    /** The game I'm playing right now, or null content when there is none. */
    @GET("games/active")
    suspend fun findActiveGame(): Response<ApiResponse<ActiveGameResponse>>

    /** Puts my own seek on the board. Only one open seek per player is allowed. */
    @POST("challenges")
    suspend fun create(@Body body: ChallengeRequest): Response<ApiResponse<ChallengeResponse>>

    /** Withdraws one of my seeks. */
    @DELETE("challenges/{id}")
    suspend fun cancel(@Path("id") id: String): Response<Unit>
}

/** Body of `POST /challenges` (backend `ChallengeCreateRequest`); only the time control is needed. */
/** Just the id: the rest of the game arrives over the socket. */
data class ActiveGameResponse(val id: String? = null)

data class ChallengeRequest(
    /** `<base seconds>+<increment seconds>`, e.g. `600+0`. */
    val timeControl: String,
    val rated: Boolean = true,
)

/** Subset of the backend `ChallengeDto` the app reads. */
data class ChallengeResponse(
    val id: String? = null,
    val creator: String? = null,
    val opponent: String? = null,
    val timeControl: String? = null,
    val category: String? = null,
    val rated: Boolean = true,
    val status: String? = null,
    val minRating: Int? = null,
    val maxRating: Int? = null,
)
