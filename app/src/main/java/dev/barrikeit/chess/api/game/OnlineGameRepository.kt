package dev.barrikeit.chess.api.game

import com.google.gson.Gson
import com.google.gson.JsonParser
import dev.barrikeit.chess.api.auth.ApiResponse
import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.auth.TokenStore
import dev.barrikeit.chess.api.challenge.ChallengeApi
import dev.barrikeit.chess.api.challenge.ChallengeRequest
import dev.barrikeit.chess.api.challenge.ChallengeResponse
import dev.barrikeit.chess.api.network.BackendConfig
import dev.barrikeit.chess.api.ws.ChessStompClient
import dev.barrikeit.chess.api.ws.StompEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.Response
import timber.log.Timber
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** What the server tells us, already parsed. */
sealed interface OnlineEvent {
    /** Something about a game: the start, a move, the clocks, a draw offer, the end. */
    data class Game(val event: GameEventDto) : OnlineEvent

    /** The opponent of a finished game offers a rematch. */
    data class RematchOffered(val challengeId: String, val from: String) : OnlineEvent

    /** The server refused something we sent (an illegal move, not our turn...). */
    data class Rejected(val message: String) : OnlineEvent

    /** The socket dropped. Call [OnlineGameRepository.connect] again to carry on. */
    object Disconnected : OnlineEvent
}

/**
 * Everything the app says to the chess backend to play a game online.
 *
 * Seeks (finding an opponent) go over REST; the game itself goes over STOMP, where the server
 * is the single source of truth: we send the move we made and it answers to both players.
 */
@Singleton
class OnlineGameRepository @Inject constructor(
    private val stomp: ChessStompClient,
    private val challenges: ChallengeApi,
    private val tokenStore: TokenStore,
) {
    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val connectLock = Mutex()

    private val _events = MutableSharedFlow<OnlineEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<OnlineEvent> = _events.asSharedFlow()

    /** Subscription id -> destination it was made on, so a frame can be told apart. */
    private val subscriptions = ConcurrentHashMap<String, String>()

    @Volatile
    private var watchedGame: String? = null

    /** The signed-in account's name; null for guests, who can't play online. */
    val username: String? get() = tokenStore.username.takeIf { !tokenStore.accessToken.isNullOrBlank() }

    init {
        scope.launch { stomp.events.collect(::onStompEvent) }
    }

    // ---------------------------------------------------------------- connection

    /**
     * Opens the socket if it isn't open and makes sure we are subscribed to our own queues (and to
     * the game being watched). Returns false if the server can't be reached in time.
     */
    suspend fun connect(): Boolean = connectLock.withLock {
        if (!stomp.isConnected) {
            val outcome = withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                coroutineScope {
                    // Listen before opening, or a fast CONNECTED would be missed.
                    val answer = async(start = CoroutineStart.UNDISPATCHED) {
                        stomp.events.first {
                            it is StompEvent.Connected || it is StompEvent.Error || it is StompEvent.Closed
                        }
                    }
                    stomp.connect()
                    answer.await()
                }
            }
            if (outcome !is StompEvent.Connected) {
                stomp.disconnect()
                return@withLock false
            }
            subscriptions.clear()
            for (queue in listOf(QUEUE_GAMES, QUEUE_CHALLENGES, QUEUE_ERRORS)) subscribe(queue)
            watchedGame?.let { subscribe("${BackendConfig.STOMP_TOPIC_PREFIX}/games/$it") }
        }
        true
    }

    fun disconnect() {
        watchedGame = null
        subscriptions.clear()
        stomp.disconnect()
    }

    private fun subscribe(destination: String) {
        subscriptions[stomp.subscribe(destination)] = destination
    }

    /** Starts listening to the moves of [gameId]. Survives a reconnect. */
    fun watch(gameId: String) {
        val topic = "${BackendConfig.STOMP_TOPIC_PREFIX}/games/$gameId"
        // A game left running keeps its subscription: don't take it a second time on resuming.
        val already = watchedGame == gameId && subscriptions.containsValue(topic)
        watchedGame = gameId
        if (stomp.isConnected && !already) subscribe(topic)
    }

    // ---------------------------------------------------------------- actions

    fun accept(challengeId: String) = send("/challenges/$challengeId/accept")

    fun move(gameId: String, from: String, to: String, promotion: String?) =
        send("/games/$gameId/move", gson.toJson(MoveBody(from, to, promotion)))

    fun resign(gameId: String) = send("/games/$gameId/resign")
    fun offerDraw(gameId: String) = send("/games/$gameId/draw/offer")
    fun acceptDraw(gameId: String) = send("/games/$gameId/draw/accept")
    fun declineDraw(gameId: String) = send("/games/$gameId/draw/decline")

    /** Asks for the full position, clocks and moves (answer: a STATE event). */
    fun requestState(gameId: String) = send("/games/$gameId/state")

    fun rematch(gameId: String) = send("/games/$gameId/rematch")

    private fun send(path: String, body: String = "") =
        stomp.send(BackendConfig.STOMP_APP_PREFIX + path, body)

    // ---------------------------------------------------------------- seeks (REST)

    suspend fun openSeeks(timeControl: String): AuthResult<List<ChallengeResponse>> = call {
        challenges.findOpen(categoryOf(timeControl)).content().orEmpty()
    }

    suspend fun createSeek(timeControl: String): AuthResult<ChallengeResponse> = call {
        challenges.create(ChallengeRequest(timeControl)).content()
            ?: throw IOException("Empty server response")
    }

    /**
     * Withdraws seeks of [me] that an earlier run (a closed app, a lost connection) left on the
     * board. The server allows one open seek per player, so a stale one would block a new search.
     */
    suspend fun cancelStaleSeeks(me: String) {
        val mine = (call { challenges.findMine().content().orEmpty() } as? AuthResult.Success)?.data ?: return
        mine.filter { it.opponent == null && it.creator.equals(me, ignoreCase = true) }
            .forEach { it.id?.let { id -> cancelSeek(id) } }
    }

    /** The id of the game I'm in right now (a closed app, a dropped connection), if there is one. */
    suspend fun activeGameId(): String? =
        (call { challenges.findActiveGame().content()?.id } as? AuthResult.Success)?.data

    suspend fun cancelSeek(id: String): AuthResult<Unit> = call {
        val response = challenges.cancel(id)
        if (!response.isSuccessful) throw ServerRefusal(response.failure())
    }

    // ---------------------------------------------------------------- incoming

    private fun onStompEvent(event: StompEvent) {
        when (event) {
            is StompEvent.Message -> runCatching { onMessage(event) }
                .onFailure { Timber.tag(TAG).w(it, "Unreadable frame on %s", event.destination) }

            is StompEvent.Error -> {
                Timber.tag(TAG).w("STOMP error: %s", event.message)
                _events.tryEmit(OnlineEvent.Disconnected)
            }

            StompEvent.Closed -> _events.tryEmit(OnlineEvent.Disconnected)
            StompEvent.Connected -> Unit
        }
    }

    private fun onMessage(message: StompEvent.Message) {
        val destination = subscriptions[message.subscription] ?: message.destination
        when {
            destination == QUEUE_ERRORS -> {
                val error = gson.fromJson(message.body, ErrorDto::class.java)
                _events.tryEmit(OnlineEvent.Rejected(error.message ?: "The server refused that."))
            }

            destination == QUEUE_CHALLENGES -> {
                // The opponent gets a CHALLENGE event; our own offer comes back as a bare challenge.
                if (!JsonParser.parseString(message.body).asJsonObject.has("type")) return
                val event = gson.fromJson(message.body, GameEventDto::class.java)
                val offer = event.challenge ?: return
                _events.tryEmit(OnlineEvent.RematchOffered(offer.id ?: return, offer.creator.orEmpty()))
            }

            destination == QUEUE_GAMES || destination.startsWith("${BackendConfig.STOMP_TOPIC_PREFIX}/games/") ->
                _events.tryEmit(OnlineEvent.Game(gson.fromJson(message.body, GameEventDto::class.java)))
        }
    }

    // ---------------------------------------------------------------- helpers

    private class MoveBody(val from: String, val to: String, val promotion: String?)

    private class ServerRefusal(message: String) : Exception(message)

    private inline fun <T> call(block: () -> T): AuthResult<T> =
        try {
            AuthResult.Success(block())
        } catch (e: ServerRefusal) {
            AuthResult.Failure(e.message.orEmpty())
        } catch (e: IOException) {
            AuthResult.Failure("Can't reach the server. Check your connection.")
        } catch (e: Exception) {
            AuthResult.Failure(e.message ?: "Something went wrong")
        }

    /** The payload of a successful response, or a [ServerRefusal] carrying the server's message. */
    private fun <T> Response<ApiResponse<T>>.content(): T? {
        if (!isSuccessful) throw ServerRefusal(failure())
        return body()?.content
    }

    private fun Response<*>.failure(): String {
        if (code() == 401) return "Your session has expired. Sign in again."
        val raw = errorBody()?.string().orEmpty()
        val message = runCatching { gson.fromJson(raw, ApiResponse::class.java).message }.getOrNull()
        return message?.takeIf { it.isNotBlank() } ?: "Request failed (${code()})"
    }

    companion object {
        private const val TAG = "OnlineGame"
        private const val CONNECT_TIMEOUT_MS = 8_000L
        private const val QUEUE_GAMES = "${BackendConfig.STOMP_USER_PREFIX}${BackendConfig.STOMP_QUEUE_PREFIX}/games"
        private const val QUEUE_CHALLENGES =
            "${BackendConfig.STOMP_USER_PREFIX}${BackendConfig.STOMP_QUEUE_PREFIX}/challenges"
        private const val QUEUE_ERRORS = "${BackendConfig.STOMP_USER_PREFIX}${BackendConfig.STOMP_QUEUE_PREFIX}/errors"

        /** The backend's rating category of a `base+increment` time control (seconds). */
        fun categoryOf(timeControl: String): String {
            val (base, increment) = timeControl.split('+').map { it.toIntOrNull() ?: 0 }
                .let { it.getOrElse(0) { 0 } to it.getOrElse(1) { 0 } }
            val estimated = base + 40 * increment
            return when {
                estimated < 180 -> "BULLET"
                estimated < 480 -> "BLITZ"
                estimated < 1500 -> "RAPID"
                else -> "CLASSICAL"
            }
        }
    }
}
