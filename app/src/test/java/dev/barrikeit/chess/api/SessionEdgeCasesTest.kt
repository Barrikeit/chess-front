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
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import timber.log.Timber
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Sessions under load, switched accounts, broken answers, and what reaches the logs. */
class SessionEdgeCasesTest {

    @Volatile
    private var validAccess = "none"

    @Volatile
    private var onRefresh: (RecordedRequest) -> MockResponse = { renewed() }

    @Volatile
    private var onLogin: () -> MockResponse = {
        validAccess = "B1"
        tokens("B1", "S1")
    }

    private val backend = FakeBackend(::answer)
    private val auth = backend.auth
    private val store = backend.tokenStore
    private val users = UserRepository(backend.retrofit.create(UserApi::class.java), store)
    private val challenges = backend.retrofit.create(ChallengeApi::class.java)
    private val sessionEnds = AtomicInteger().also { count -> auth.onSessionEnd { count.incrementAndGet() } }

    private val logs = CopyOnWriteArrayList<String>()
    private val tree = object : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            logs += "$message ${t?.stackTraceToString().orEmpty()}"
        }
    }.also(Timber::plant)

    private fun renewed(): MockResponse {
        validAccess = "A2"
        return tokens("A2", "R2")
    }

    private fun answer(request: RecordedRequest): MockResponse = when {
        request.path == "/auth/refresh" -> onRefresh(request)
        request.path == "/auth/login" -> onLogin()
        request.path.startsWith("/auth/") -> json(200)
        request.bearer != validAccess -> expired()
        else -> json(200, """{"status":"OK","content":{"username":"${request.path.substringAfterLast('/')}"}}""")
    }

    private fun expired() = problem(401, "SESSION_EXPIRED", "Your session has expired.")

    @After
    fun tearDown() {
        Timber.uproot(tree)
        backend.close()
    }

    @Test
    fun `forty calls refused together share one refresh`() = runBlocking {
        store.save("A1", "R1", "magnus")
        onRefresh = {
            Thread.sleep(300)
            renewed()
        }

        val results = withTimeout(20_000) {
            List(40) { async(Dispatchers.IO) { users.currentUser() } }.awaitAll()
        }

        assertTrue(results.all { it is AuthResult.Success })
        assertEquals(1, backend.requestsTo("/auth/refresh").size)
    }

    @Test
    fun `an old refresh that succeeds does not touch the next account`() = switchAccountDuringRefresh {
        tokens("A2", "R2")
    }

    @Test
    fun `an old refresh that is refused does not end the next account's session`() = switchAccountDuringRefresh {
        expired()
    }

    private fun switchAccountDuringRefresh(oldAnswer: () -> MockResponse) = runBlocking {
        store.save("A1", "R1", "magnus")
        val refreshing = CountDownLatch(1)
        val switched = CountDownLatch(1)
        onRefresh = {
            refreshing.countDown()
            switched.await(5, TimeUnit.SECONDS)
            oldAnswer()
        }

        val oldCall = async(Dispatchers.IO) { users.currentUser() }
        refreshing.await(5, TimeUnit.SECONDS)
        auth.logout()
        assertTrue(auth.login("anna", "Abcdef1#") is AuthResult.Success)
        val endsBefore = sessionEnds.get()
        switched.countDown()

        assertTrue(oldCall.await() is AuthResult.Failure)
        assertEquals(listOf("B1", "S1", "anna"), listOf(store.accessToken, store.refreshToken, store.username))
        assertEquals(endsBefore, sessionEnds.get())
        assertFalse(auth.sessionExpired.value)
        // The old account's call was never repeated with the new account's token.
        assertEquals(listOf("A1"), backend.requestsTo("/users/magnus").map { it.bearer })
        assertEquals("anna", (users.currentUser() as AuthResult.Success).data.username)
    }

    @Test
    fun `a refresh answer missing a token changes nothing`() = runBlocking {
        for (body in listOf(
            """{"content":{"token":"A2"}}""",
            """{"content":{"refreshToken":"R2"}}""",
            """{"content":{"token":"","refreshToken":"R2"}}""",
            """{"content":null}""",
            "{}",
            "",
            "<html>proxy</html>",
        )) {
            store.save("A1", "R1", "magnus")
            onRefresh = { json(200, body) }

            val result = users.currentUser() as AuthResult.Failure

            assertTrue(body, result.message.isNotBlank() && !result.message.contains('<'))
            assertEquals(body, listOf("A1", "R1", "magnus"), listOf(store.accessToken, store.refreshToken, store.username))
        }
        assertEquals(0, sessionEnds.get())
    }

    @Test
    fun `only a 401 from refresh ends the session`() = runBlocking {
        for (status in listOf(400, 403, 404, 429, 500, 502, 503)) {
            store.save("A1", "R1", "magnus")
            onRefresh = { json(status, "<html>nope</html>") }

            assertTrue(users.currentUser() is AuthResult.Failure)

            assertEquals("$status", "A1", store.accessToken)
        }
        assertEquals(0, sessionEnds.get())

        onRefresh = { json(401, "") }
        users.currentUser()
        assertFalse(auth.isLoggedIn)
        assertNull(store.username)
        assertEquals(1, sessionEnds.get())
    }

    @Test
    fun `a session can be renewed again and again`() = runBlocking {
        store.save("A1", "R1", "magnus")
        var n = 1
        onRefresh = { request ->
            if (request.headers["refresh-token"] != "R$n") {
                expired()
            } else {
                n++
                validAccess = "A$n"
                tokens("A$n", "R$n")
            }
        }

        repeat(4) {
            validAccess = "none"
            assertTrue(users.currentUser() is AuthResult.Success)
        }

        assertEquals("A5", store.accessToken)
        assertEquals(4, backend.requestsTo("/auth/refresh").size)
    }

    @Test
    fun `challenge and online calls show the server's title`() = runBlocking {
        validAccess = "A1"
        store.save("A1", "R1", "magnus")
        val refusing = FakeBackend { problem(409, "CONFLICT", "You already have an open challenge.") }
        try {
            refusing.tokenStore.save("A1", "R1", "magnus")
            val online = OnlineGameRepository(
                ChessStompClient(refusing.tokenStore),
                refusing.retrofit.create(ChallengeApi::class.java),
                refusing.tokenStore,
                refusing.auth,
            )
            val expected = AuthResult.Failure("You already have an open challenge.", "CONFLICT")
            assertEquals(expected, online.createSeek("600+0"))
            assertEquals(expected, online.openSeeks("600+0"))
            assertEquals(expected, online.cancelSeek("1"))
        } finally {
            refusing.close()
        }
    }

    @Test
    fun `no password, token, code or email is logged`() = runBlocking {
        onLogin = { tokens("access-secret", "refresh-secret") }
        onRefresh = {
            validAccess = "access-two"
            tokens("access-two", "refresh-two")
        }

        auth.register("magnus", "magnus@example.com", "Abcdef1#")
        auth.verify("magnus", "135790")
        auth.resendCode("magnus")
        auth.login("magnus", "Abcdef1#")
        assertTrue(users.currentUser() is AuthResult.Success)
        challenges.findActiveGame()
        auth.logout()
        withTimeout(5_000) { while (backend.requestsTo("/auth/logout").isEmpty()) delay(20) }

        assertTrue("requests are logged", logs.any { it.contains("/auth/login") })
        for (secret in listOf(
            "Abcdef1#", "135790", "magnus@example.com", "magnus%40",
            "access-secret", "refresh-secret", "access-two", "refresh-two",
        )) {
            assertFalse(secret, logs.any { it.contains(secret) })
        }
    }
}
