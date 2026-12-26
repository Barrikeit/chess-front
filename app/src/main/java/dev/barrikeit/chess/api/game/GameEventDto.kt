package dev.barrikeit.chess.api.game

/**
 * Everything chess-ws pushes about a game, in one flat shape (backend `GameEvent`). Which fields
 * are set depends on [type]: GAME_STARTED and STATE carry the whole position, MOVE one move plus
 * the clocks, CLOCK only the clocks, DRAW_OFFERED the offering side, GAME_OVER the outcome and
 * rating change, CHALLENGE a rematch offer. Absent fields are null.
 */
data class GameEventDto(
    val type: String? = null,
    val gameId: String? = null,
    val white: String? = null,
    val black: String? = null,
    val timeControl: String? = null,
    val fen: String? = null,
    /** WHITE or BLACK: the side to move. */
    val turn: String? = null,
    /** Half-moves played so far. */
    val ply: Int? = null,
    val san: String? = null,
    /** The move as `e2e4` / `e7e8q`. */
    val uci: String? = null,
    /** Every move so far in SAN (GAME_STARTED and STATE only). */
    val moves: List<String>? = null,
    val whiteMillis: Long? = null,
    val blackMillis: Long? = null,
    val status: String? = null,
    val result: String? = null,
    val termination: String? = null,
    /** WHITE or BLACK. */
    val drawOfferedBy: String? = null,
    val whiteRatingBefore: Int? = null,
    val whiteRatingAfter: Int? = null,
    val blackRatingBefore: Int? = null,
    val blackRatingAfter: Int? = null,
    /** The rematch offer of a CHALLENGE event. */
    val challenge: ChallengeEventDto? = null,
)

/** The challenge inside a CHALLENGE event: who is offering what. */
data class ChallengeEventDto(
    val id: String? = null,
    val creator: String? = null,
    val timeControl: String? = null,
)

/** A rejected action, from `/user/queue/errors`. */
data class ErrorDto(
    val error: String? = null,
    val message: String? = null,
)
