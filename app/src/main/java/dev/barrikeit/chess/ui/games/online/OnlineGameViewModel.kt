package dev.barrikeit.chess.ui.games.online

import android.os.SystemClock
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.challenge.ChallengeResponse
import dev.barrikeit.chess.api.game.GameEventDto
import dev.barrikeit.chess.api.game.OnlineEvent
import dev.barrikeit.chess.api.game.OnlineGameRepository
import dev.barrikeit.chess.domain.model.board.Position
import dev.barrikeit.chess.domain.model.moves.BoardMove
import dev.barrikeit.chess.domain.model.moves.Promotion
import dev.barrikeit.chess.domain.model.pieces.Bishop
import dev.barrikeit.chess.domain.model.pieces.Knight
import dev.barrikeit.chess.domain.model.pieces.Pawn
import dev.barrikeit.chess.domain.model.pieces.Piece
import dev.barrikeit.chess.domain.model.pieces.Queen
import dev.barrikeit.chess.domain.model.pieces.Rook
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.controller.GameController
import dev.barrikeit.chess.ui.games.controller.GameStatus
import dev.barrikeit.chess.ui.games.states.GameMetaData
import dev.barrikeit.chess.ui.games.states.GameScreenState
import dev.barrikeit.chess.ui.games.states.GameSnapshotState
import dev.barrikeit.chess.ui.games.states.applyAmbiguity
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

/** Where an online game is: from looking for an opponent to the final result. */
enum class OnlinePhase {
    /** No opponent yet. The match overlay shows the search. */
    SEARCHING,

    /** An opponent has accepted. The overlay introduces the two players, then gives way to the board. */
    FOUND,

    /** The game is on (or over: see [OnlineGameUiState.outcome]). */
    PLAYING,

    /** The search or the connection failed. The overlay says why and offers a retry. */
    FAILED,
}

/**
 * The server's clocks as of [atMillis] (an [SystemClock.elapsedRealtime] reading). Whoever is
 * [running] has been losing time since then, so the screen can count down between updates.
 */
data class ClockSnapshot(
    val whiteMillis: Long,
    val blackMillis: Long,
    val running: Side?,
    val atMillis: Long,
) {
    fun remaining(side: Side, now: Long): Long {
        val base = if (side == Side.WHITE) whiteMillis else blackMillis
        return if (running == side) (base - (now - atMillis)).coerceAtLeast(0) else base
    }
}

/** How a finished game ended, from the point of view of the player using this device. */
data class OnlineOutcome(
    /** True for a win, false for a loss, null for a draw. */
    val won: Boolean?,
    /** Why it ended, as the server words it ("bob won by checkmate"). */
    val reason: String,
    val ratingBefore: Int?,
    val ratingAfter: Int?,
)

data class OnlineGameUiState(
    val phase: OnlinePhase = OnlinePhase.SEARCHING,
    val timeControl: String = DEFAULT_TIME_CONTROL,
    val me: String? = null,
    val opponent: String? = null,
    val mySide: Side? = null,
    /** Why the phase is [OnlinePhase.FAILED]. */
    val failure: String? = null,
    /** The socket dropped mid-game and we are getting back. */
    val reconnecting: Boolean = false,
    val clock: ClockSnapshot? = null,
    val drawOfferedBy: Side? = null,
    val outcome: OnlineOutcome? = null,
    /** Who is offering a rematch of the game that just ended. */
    val rematchOfferedBy: String? = null,
    val rematchRequested: Boolean = false,
    /** A short message about something the server refused. */
    val notice: String? = null,
) {
    val inGame: Boolean get() = (phase == OnlinePhase.PLAYING || phase == OnlinePhase.FOUND) && outcome == null
}

const val DEFAULT_TIME_CONTROL = "600+0"

/**
 * One online game, start to finish. It finds an opponent over REST + the socket, mirrors the
 * server's game onto the board (the server's engine is the single source of truth: our own moves
 * are shown at once, then confirmed or rolled back by what the server says), and keeps the clocks.
 */
@HiltViewModel
class OnlineGameViewModel @Inject constructor(
    private val repository: OnlineGameRepository,
) : ViewModel() {

    private val _state = mutableStateOf(GameScreenState())
    val state: State<GameScreenState> = _state

    val gameController = GameController(
        getGameScreenState = { _state.value },
        setGameScreenState = { _state.value = it },
    )

    var ui by mutableStateOf(OnlineGameUiState())
        private set

    private var gameId: String? = null
    private var searchJob: Job? = null
    private var reconnectJob: Job? = null
    private var noticeJob: Job? = null

    init {
        gameController.onMoveMade = ::sendMove
        viewModelScope.launch { repository.events.collect(::onEvent) }
        startSearch()
    }

    // ---------------------------------------------------------------- search

    /** Looks for an opponent: joins someone's open seek, or puts out our own and waits for a taker. */
    fun startSearch() {
        searchJob?.cancel()
        reconnectJob?.cancel()
        gameId = null
        resumingId = null
        gameController.playerSide = null
        gameController.reset()
        ui = OnlineGameUiState(me = repository.username)
        searchJob = viewModelScope.launch { search() }
    }

    private suspend fun search() {
        val me = repository.username ?: return fail("Sign in to play online.")
        var seek: ChallengeResponse? = null
        var clearedStale = false
        try {
            val deadline = SystemClock.elapsedRealtime() + SEARCH_TIMEOUT_MS
            while (true) { // ends by return, or by being cancelled in one of the calls below
                if (SystemClock.elapsedRealtime() > deadline) {
                    return fail("Nobody is looking for a game right now. Try again in a moment.")
                }
                if (!repository.connect()) return fail("Can't reach the game server. Check your connection.")
                if (!clearedStale) {
                    // One live game per player: if we're still in one, go back to it instead of searching.
                    repository.activeGameId()?.let { return resume(it) }
                    repository.cancelStaleSeeks(me)
                    clearedStale = true
                }

                val seeks = when (val result = repository.openSeeks(ui.timeControl)) {
                    is AuthResult.Success -> result.data
                    is AuthResult.Failure -> return fail(result.message)
                }
                // Two players searching at once would each take the other's seek and both be refused,
                // so with a seek of our own only the one who sorts last joins.
                val joinable = seeks.firstOrNull {
                    it.id != null && it.opponent == null && !it.creator.equals(me, ignoreCase = true) &&
                            it.timeControl == ui.timeControl &&
                            (seek == null || it.creator.orEmpty().lowercase() < me.lowercase())
                }
                if (joinable != null) {
                    repository.accept(joinable.id!!)
                } else if (seek == null) {
                    seek = when (val result = repository.createSeek(ui.timeControl)) {
                        is AuthResult.Success -> result.data
                        is AuthResult.Failure -> return fail(result.message)
                    }
                }
                delay(SEARCH_POLL_MS)
            }
        } finally {
            // A finished or abandoned search must not leave a seek on the board for others to take.
            seek?.id?.let { id -> withContext(NonCancellable) { repository.cancelSeek(id) } }
        }
    }

    /** Rejoins a game that is still running: the server's /state snapshot rebuilds the board. */
    private suspend fun resume(id: String) {
        resumingId = id
        gameId = id
        repository.watch(id)
        repository.requestState(id)
        delay(RESUME_WAIT_MS) // cancelled by onResumed as soon as the snapshot arrives
        resumingId = null
        gameId = null
        fail("Couldn't rejoin your game. Try again in a moment.")
    }

    private fun onResumed(e: GameEventDto) {
        onGameStarted(e)
        rebuild(e.moves.orEmpty())
        updateClock(e, keepRunning = false)
        ui = ui.copy(phase = OnlinePhase.PLAYING, drawOfferedBy = e.drawOfferedBy.toSide())
    }

    private fun fail(message: String) {
        ui = ui.copy(phase = OnlinePhase.FAILED, failure = message)
    }

    /** Steps out of a game without giving it up: it stays live on the server and can be resumed. */
    fun pause() {
        searchJob?.cancel()
        reconnectJob?.cancel()
    }

    /** Stops looking (or leaves the game for good). The screen goes back after this. */
    fun leave() {
        searchJob?.cancel()
        reconnectJob?.cancel()
        if (ui.inGame) gameId?.let(repository::resign)
    }

    // ---------------------------------------------------------------- the game

    private fun onEvent(event: OnlineEvent) {
        when (event) {
            is OnlineEvent.Game -> onGameEvent(event.event)
            is OnlineEvent.RematchOffered -> {
                if (ui.outcome != null) {
                    pendingRematch = event.challengeId
                    ui = ui.copy(rematchOfferedBy = event.from)
                }
            }

            is OnlineEvent.Rejected -> onRejected(event.message)
            OnlineEvent.Disconnected -> onDisconnected()
        }
    }

    private var pendingRematch: String? = null
    private var resumingId: String? = null

    private fun onGameEvent(e: GameEventDto) {
        if (e.type == "GAME_STARTED") return onGameStarted(e)
        if (e.type == "STATE" && e.gameId != null && e.gameId == resumingId) {
            resumingId = null
            return onResumed(e)
        }
        if (e.gameId == null || e.gameId != gameId) return
        when (e.type) {
            "MOVE" -> onMove(e)
            "CLOCK" -> updateClock(e, keepRunning = true)
            "DRAW_OFFERED" -> ui = ui.copy(drawOfferedBy = e.drawOfferedBy.toSide())
            "DRAW_DECLINED" -> ui = ui.copy(drawOfferedBy = null)
            "STATE" -> onState(e)
            "GAME_OVER" -> onGameOver(e)
        }
    }

    private fun onGameStarted(e: GameEventDto) {
        val id = e.gameId ?: return
        // Ours is the game of the player who is searching; ignore a stray start while in another.
        if (ui.inGame && gameId != id) return
        val me = repository.username ?: return
        val mySide = if (e.white.equals(me, ignoreCase = true)) Side.WHITE else Side.BLACK
        searchJob?.cancel()
        reconnectJob?.cancel()
        pendingRematch = null
        gameId = id
        repository.watch(id)

        gameController.playerSide = null
        gameController.reset(
            gameMetaData = GameMetaData.createWithDefaults().let {
                it.copy(
                    tags = it.tags
                        .plus(GameMetaData.KEY_WHITE to e.white.orEmpty())
                        .plus(GameMetaData.KEY_BLACK to e.black.orEmpty()),
                )
            },
        )
        gameController.playerSide = mySide

        ui = OnlineGameUiState(
            phase = OnlinePhase.FOUND,
            timeControl = e.timeControl ?: ui.timeControl,
            me = me,
            opponent = if (mySide == Side.WHITE) e.black else e.white,
            mySide = mySide,
            clock = clockOf(e, running = Side.WHITE),
        )
        viewModelScope.launch {
            delay(FOUND_HOLD_MS)
            if (ui.phase == OnlinePhase.FOUND) ui = ui.copy(phase = OnlinePhase.PLAYING)
        }
    }

    private fun onMove(e: GameEventDto) {
        val played = localPly()
        val ply = e.ply ?: return
        when {
            // The echo of the move we made ourselves: already on the board.
            ply <= played -> Unit
            ply == played + 1 -> {
                val uci = e.uci
                val applied = uci != null && uci.length >= 4 && gameController.applyRemoteMove(
                    from = Position.valueOf(uci.substring(0, 2).uppercase()),
                    to = Position.valueOf(uci.substring(2, 4).uppercase()),
                    promotion = uci.getOrNull(4)?.let(::promotionPiece),
                )
                if (!applied) requestState()
            }

            else -> requestState()
        }
        ui = ui.copy(drawOfferedBy = null)
        updateClock(e, keepRunning = false)
    }

    /** Full resync: the server's moves replace ours if we disagree on how many were played. */
    private fun onState(e: GameEventDto) {
        val sans = e.moves.orEmpty()
        if (sans.size != localPly()) rebuild(sans)
        ui = ui.copy(drawOfferedBy = e.drawOfferedBy.toSide())
        updateClock(e, keepRunning = false)
    }

    private fun onGameOver(e: GameEventDto) {
        val status = when (e.status) {
            "CHECKMATE" -> GameStatus.CHECKMATE
            "STALEMATE" -> GameStatus.STALEMATE
            "DRAW_BY_REPETITION" -> GameStatus.DRAW_BY_REPETITION
            "INSUFFICIENT_MATERIAL" -> GameStatus.INSUFFICIENT_MATERIAL
            "RESIGNATION", "TIME_FORFEIT", "ABANDONED" -> GameStatus.RESIGNATION
            else -> GameStatus.DRAW
        }
        // Stops the board for good. (Checkmate is already on it from the last move.)
        gameController.endGame(status)
        // The local engine words the result from whose turn it is; the server knows better.
        val game = _state.value.gameState
        _state.value = _state.value.copy(
            gameState = game.copy(
                gameMetaData = game.gameMetaData.copy(
                    tags = game.gameMetaData.tags
                        .plus(GameMetaData.KEY_RESULT to e.result.orEmpty())
                        .plus(GameMetaData.KEY_TERMINATION to e.termination.orEmpty()),
                ),
            ),
        )

        val mySide = ui.mySide
        val won = when {
            e.result?.contains("1/2") == true -> null
            e.result == "1-0" -> mySide == Side.WHITE
            else -> mySide == Side.BLACK
        }
        val before = if (mySide == Side.WHITE) e.whiteRatingBefore else e.blackRatingBefore
        val after = if (mySide == Side.WHITE) e.whiteRatingAfter else e.blackRatingAfter
        ui = ui.copy(
            outcome = OnlineOutcome(won, e.termination.orEmpty(), before, after),
            clock = ui.clock?.copy(running = null),
            drawOfferedBy = null,
            reconnecting = false,
        )
        reconnectJob?.cancel()
    }

    // ---------------------------------------------------------------- what the user does

    private fun sendMove(move: BoardMove) {
        val id = gameId ?: return
        val promotion = (move.consequence as? Promotion)?.piece?.textSymbol?.lowercase()
        repository.move(id, move.from.name.lowercase(), move.to.name.lowercase(), promotion)
        // Our move hands the clock to the opponent right away; the server's echo corrects it.
        ui.clock?.let { clock ->
            val now = SystemClock.elapsedRealtime()
            ui = ui.copy(
                clock = ClockSnapshot(
                    whiteMillis = clock.remaining(Side.WHITE, now),
                    blackMillis = clock.remaining(Side.BLACK, now),
                    running = ui.mySide?.opposite(),
                    atMillis = now,
                ),
            )
        }
    }

    fun resign() {
        if (ui.inGame) gameId?.let(repository::resign)
    }

    fun offerDraw() {
        if (ui.inGame) gameId?.let(repository::offerDraw)
    }

    fun acceptDraw() {
        gameId?.let(repository::acceptDraw)
    }

    fun declineDraw() {
        gameId?.let(repository::declineDraw)
    }

    /** After a game: asks the opponent to play again, or accepts their offer to. */
    fun rematch() {
        val offer = pendingRematch
        if (offer != null) {
            repository.accept(offer)
        } else if (!ui.rematchRequested) {
            gameId?.let(repository::rematch)
            ui = ui.copy(rematchRequested = true)
        }
    }

    // ---------------------------------------------------------------- trouble

    private fun onRejected(message: String) {
        if (ui.phase == OnlinePhase.SEARCHING) return
        showNotice(message)
        // Our board may be ahead of the server's now: ask for the truth.
        requestState()
    }

    private fun showNotice(message: String) {
        noticeJob?.cancel()
        ui = ui.copy(notice = message)
        noticeJob = viewModelScope.launch {
            delay(NOTICE_MS)
            ui = ui.copy(notice = null)
        }
    }

    private fun onDisconnected() {
        if (gameId == null || ui.phase == OnlinePhase.SEARCHING || ui.phase == OnlinePhase.FAILED) return
        if (ui.outcome != null || reconnectJob?.isActive == true) return
        ui = ui.copy(reconnecting = true)
        reconnectJob = viewModelScope.launch {
            var wait = 1_000L
            val giveUpAt = SystemClock.elapsedRealtime() + RECONNECT_FOR_MS
            while (isActive && SystemClock.elapsedRealtime() < giveUpAt) {
                delay(wait)
                if (repository.connect()) {
                    requestState()
                    ui = ui.copy(reconnecting = false)
                    return@launch
                }
                wait = (wait * 2).coerceAtMost(5_000L)
            }
            fail("Lost the connection to the game server.")
        }
    }

    private fun requestState() {
        gameId?.let(repository::requestState)
    }

    // ---------------------------------------------------------------- helpers

    /** Half-moves on the board. */
    private fun localPly() = _state.value.gameState.states.size - 1

    private fun clockOf(e: GameEventDto, running: Side?) = ClockSnapshot(
        whiteMillis = e.whiteMillis ?: 0,
        blackMillis = e.blackMillis ?: 0,
        running = running,
        atMillis = SystemClock.elapsedRealtime(),
    )

    private fun updateClock(e: GameEventDto, keepRunning: Boolean) {
        if (e.whiteMillis == null || e.blackMillis == null || ui.outcome != null) return
        val running = when {
            keepRunning -> _state.value.gameState.currentSnapshotState.turn
            e.status != null && e.status != "IN_PROGRESS" -> null
            else -> e.turn.toSide() ?: _state.value.gameState.currentSnapshotState.turn
        }
        ui = ui.copy(clock = clockOf(e, running))
    }

    /** Rebuilds the board from the server's list of moves. Gives up quietly if one doesn't fit. */
    private fun rebuild(sans: List<String>) {
        val side = gameController.playerSide
        val metadata = _state.value.gameState.gameMetaData
        gameController.playerSide = null
        gameController.reset(GameSnapshotState(), metadata)
        for (san in sans) {
            val snapshot = _state.value.gameState.currentSnapshotState
            val wanted = san.trimEnd('+', '#')
            // The engine writes squares in capitals ("E4"), so compare ignoring case and tell a pawn
            // capture ("bxc3") from a bishop one ("Bxc3") by whether the SAN opens with a piece letter.
            val isPieceMove = wanted.first() in "KQRBN"
            val move = snapshot.board.pieces(snapshot.turn).keys
                .flatMap { snapshot.legalMovesFrom(it) }
                .firstOrNull {
                    val text = it.applyAmbiguity(snapshot).toString(useFigurineNotation = false)
                    text.equals(wanted, ignoreCase = true) && (text.startsWith("O") || (it.piece !is Pawn) == isPieceMove)
                }
            if (move == null) {
                Timber.tag(TAG).w("Can't place %s while rebuilding the game", san)
                break
            }
            gameController.applyRemoteMove(move.from, move.to, (move.consequence as? Promotion)?.piece)
        }
        gameController.playerSide = side
    }

    private fun promotionPiece(letter: Char): Piece? {
        val side = _state.value.gameState.currentSnapshotState.turn
        return when (letter.lowercaseChar()) {
            'q' -> Queen(side)
            'r' -> Rook(side)
            'b' -> Bishop(side)
            'n' -> Knight(side)
            else -> null
        }
    }

    private fun String?.toSide(): Side? = when (this) {
        "WHITE" -> Side.WHITE
        "BLACK" -> Side.BLACK
        else -> null
    }

    override fun onCleared() {
        // A game left running keeps the socket open: closing it would have the server write the
        // player off after a minute. Anything else just closes it.
        if (!ui.inGame) repository.disconnect()
    }

    private companion object {
        const val TAG = "OnlineGame"
        const val SEARCH_POLL_MS = 2_500L
        const val RESUME_WAIT_MS = 6_000L
        const val SEARCH_TIMEOUT_MS = 120_000L
        const val FOUND_HOLD_MS = 2_200L
        const val NOTICE_MS = 3_000L
        const val RECONNECT_FOR_MS = 45_000L
    }
}
