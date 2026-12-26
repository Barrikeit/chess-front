package dev.barrikeit.chess.api

import dev.barrikeit.chess.api.auth.AuthResult
import dev.barrikeit.chess.api.challenge.ChallengeApi
import dev.barrikeit.chess.api.game.OnlineGameRepository
import dev.barrikeit.chess.api.user.UserApi
import dev.barrikeit.chess.api.user.UserRepository
import dev.barrikeit.chess.api.ws.ChessStompClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Renewing, ending and leaving a session, over real HTTP. */
class SessionTest {

    @Volatile
    private var validAccess = "A1"

    /** What `/auth/refresh` answers. By default a new pair, which becomes the valid one. */
    @Volatile
    private var onRefresh: () -> MockResponse = {
        validAccess = "A2"
        tokens("A2", "R2")
    }

    private val backend = FakeBackend(::answer)
    private val auth = backend.auth
    private val store = backend.tokenStore
    private val users = UserRepository(backend.retrofit.create(UserApi::class.java), store)
    private val sessionEnds = AtomicInteger().also { count -> auth.onSessionEnd { count.incrementAndGet() } }

    private fun answer(request: RecordedRequest): MockResponse = when {
        request.path == "/auth/refresh" -> onRefresh()
        request.path.startsWith("/auth/") -> json(200)
        request.bearer != validAccess -> problem(401, "SESSION_EXPIRED", "Your session has expired.")
        request.path == "/games/active" -> json(200)
        else -> json(200, """{"status":"OK","content":{"username":"magnus"}}""")
    }

    private fun signIn() = store.save("A1", "R1", "magnus")

    private fun expireAccess() {
        validAccess = "none"
    }

    @After
    fun tearDown() = backend.close()

    @Test
    fun `an expired access token is renewed and the call repeated with the new one`() = runBlocking {
        signIn()
        expireAccess()

        assertTrue(users.currentUser() is AuthResult.Success)

        assertEquals(listOf("A1", "A2"), backend.requestsTo("/users/magnus").map { it.bearer })
        val refresh = backend.requestsTo("/auth/refresh").single()
        assertEquals("R1", refresh.headers["refresh-token"])
        assertNull(refresh.headers["Authorization"])
        assertEquals("chess-rest", refresh.headers["app-called-service"])
        assertEquals(listOf("A2", "R2", "magnus"), listOf(store.accessToken, store.refreshToken, store.username))
        assertEquals(0, sessionEnds.get())
    }

    /** More calls than OkHttp runs at once per host, so waiting ones can't block the refresh. */
    @Test
    fun `calls refused together share one refresh`() = runBlocking {
        signIn()
        expireAccess()
        onRefresh = {
            Thread.sleep(300)
            validAccess = "A2"
            tokens("A2", "R2")
        }

        val results = withTimeout(8_000) {
            List(12) { async(Dispatchers.IO) { users.currentUser() } }.awaitAll()
        }

        assertTrue(results.all { it is AuthResult.Success })
        assertEquals(1, backend.requestsTo("/auth/refresh").size)
    }

    @Test
    fun `a call is repeated only once`() = runBlocking {
        signIn()
        expireAccess()
        onRefresh = { tokens("A2", "R2") } // but A2 is refused too

        val result = users.currentUser()

        assertEquals("Your session has expired.", (result as AuthResult.Failure).message)
        assertEquals(2, backend.requestsTo("/users/magnus").size)
        assertEquals(1, backend.requestsTo("/auth/refresh").size)
        assertTrue(auth.isLoggedIn)
    }

    @Test
    fun `a refused refresh ends the session and is reported once`() = runBlocking {
        signIn()
        expireAccess()
        onRefresh = { problem(401, "SESSION_EXPIRED", "Your session has expired.") }

        List(4) { async(Dispatchers.IO) { users.currentUser() } }.awaitAll()

        assertFalse(auth.isLoggedIn)
        assertNull(store.refreshToken)
        assertEquals(1, sessionEnds.get())
        assertTrue(auth.sessionExpired.value)
        assertTrue(auth.takeSessionExpired())
        assertFalse(auth.takeSessionExpired())
    }

    @Test
    fun `too many refreshes keep the user signed in and say why`() = runBlocking {
        signIn()
        expireAccess()
        onRefresh = { json(429, """{"status":429,"error":"Too Many Requests","message":"Slow down."}""") }

        assertEquals(AuthResult.Failure("Slow down."), users.currentUser())
        assertStillSignedIn()
    }

    @Test
    fun `a network error while refreshing keeps the user signed in`() = runBlocking {
        signIn()
        expireAccess()
        onRefresh = { MockResponse.Builder().onRequestStart(SocketEffect.CloseSocket()).build() }

        val result = users.currentUser() as AuthResult.Failure
        assertEquals("Can't reach the server. Check your connection.", result.message)
        assertStillSignedIn()
    }

    @Test
    fun `a refresh answer that is not JSON keeps the user signed in`() = runBlocking {
        signIn()
        expireAccess()
        onRefresh = { json(200, "[1]") }

        assertTrue(users.currentUser() is AuthResult.Failure)
        assertStillSignedIn()
    }

    private fun assertStillSignedIn() {
        assertEquals("R1", store.refreshToken)
        assertEquals(0, sessionEnds.get())
        assertFalse(auth.sessionExpired.value)
    }

    @Test
    fun `signing out during a refresh stays signed out and revokes the new pair`() {
        signIn()
        expireAccess()
        val refreshing = CountDownLatch(1)
        val signedOut = CountDownLatch(1)
        onRefresh = {
            refreshing.countDown()
            signedOut.await(5, TimeUnit.SECONDS)
            tokens("A2", "R2")
        }

        runBlocking {
            val call = async(Dispatchers.IO) { users.currentUser() }
            refreshing.await(5, TimeUnit.SECONDS)
            auth.logout()
            signedOut.countDown()
            assertTrue(call.await() is AuthResult.Failure)
            awaitRequests("/auth/logout", 2)
        }

        assertFalse(auth.isLoggedIn)
        assertNull(store.accessToken)
        assertFalse(auth.sessionExpired.value)
        assertEquals(setOf("R1", "R2"), backend.requestsTo("/auth/logout").map { it.headers["refresh-token"] }.toSet())
    }

    @Test
    fun `a call of the previous account is not repeated as the next one`() = runBlocking {
        signIn()
        store.replace("A1", "A2", "R2")
        store.save("B1", "S1", "anna")

        assertNull(auth.renew("A1"))
        assertNull(auth.renew("A2"))
        assertEquals(0, backend.requests.size)
        assertEquals("B1", store.accessToken)
    }

    @Test
    fun `cancelling the caller does not lose the new pair`() = runBlocking {
        signIn()
        val refreshing = CountDownLatch(1)
        onRefresh = {
            refreshing.countDown()
            Thread.sleep(200)
            tokens("A2", "R2")
        }

        val job = launch(Dispatchers.IO) { auth.renew("A1") }
        refreshing.await(5, TimeUnit.SECONDS)
        job.cancel()
        job.join()

        assertEquals("R2", store.refreshToken)
    }

    @Test
    fun `guests and auth calls never refresh`() = runBlocking {
        auth.loginAsGuest()
        backend.retrofit.create(ChallengeApi::class.java).findActiveGame()
        assertTrue(auth.isGuest)

        signIn()
        auth.login("magnus", "wrong")
        assertNull(backend.requestsTo("/auth/login").single().headers["Authorization"])
        assertEquals(0, backend.requestsTo("/auth/refresh").size)
    }

    @Test
    fun `signing out sends the refresh token and closes the game connection`() = runBlocking {
        signIn()

        auth.logout()

        awaitRequests("/auth/logout", 1)
        assertEquals("R1", backend.requestsTo("/auth/logout").single().headers["refresh-token"])
        assertEquals(1, sessionEnds.get())
        assertFalse(auth.isLoggedIn)
        assertFalse(auth.sessionExpired.value)
    }

    @Test
    fun `connecting to the game server renews the token first`() = runBlocking {
        val online = onlineGames()
        signIn()
        expireAccess()

        val connecting = launch(Dispatchers.IO) { online.connect() } // there is no game server here
        awaitRequests("/games/active", 2)
        connecting.cancel()
        assertEquals("A2", store.accessToken)
    }

    @Test
    fun `connecting with a dead session gives up`() = runBlocking {
        val online = onlineGames()
        signIn()
        expireAccess()
        onRefresh = { problem(401, "SESSION_EXPIRED", "Your session has expired.") }

        assertFalse(withTimeout(5_000) { online.connect() })
        assertTrue(auth.sessionExpired.value)
    }

    private fun onlineGames() = OnlineGameRepository(
        ChessStompClient(store), backend.retrofit.create(ChallengeApi::class.java), store, auth,
    )

    private suspend fun awaitRequests(path: String, count: Int) = withTimeout(5_000) {
        while (backend.requestsTo(path).size < count) delay(20)
    }
}
