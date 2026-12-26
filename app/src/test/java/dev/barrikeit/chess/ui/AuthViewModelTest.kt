package dev.barrikeit.chess.ui

import androidx.lifecycle.SavedStateHandle
import dev.barrikeit.chess.api.FakeBackend
import dev.barrikeit.chess.api.json
import dev.barrikeit.chess.api.path
import dev.barrikeit.chess.api.problem
import dev.barrikeit.chess.api.tokens
import dev.barrikeit.chess.ui.settings.auth.AuthMode
import dev.barrikeit.chess.ui.settings.auth.AuthUiState
import dev.barrikeit.chess.ui.settings.auth.AuthValidation
import dev.barrikeit.chess.ui.settings.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The login, sign up and verify forms, over real HTTP. */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val main = StandardTestDispatcher()
    private val answers = java.util.concurrent.ConcurrentHashMap<String, MockResponse>()
    private val backend = FakeBackend { answers[it.path] ?: json(200) }
    private val savedState = SavedStateHandle()
    private lateinit var viewModel: AuthViewModel
    private var authenticated = 0

    private val ui: AuthUiState get() = viewModel.uiState

    @Before
    fun setUp() {
        Dispatchers.setMain(main)
        viewModel = AuthViewModel(backend.auth, savedState)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        backend.close()
    }

    /** Lets the call in progress finish; the resend wait only moves when told to. */
    private fun settle() {
        val deadline = System.nanoTime() + 5_000_000_000
        main.scheduler.runCurrent()
        while (ui.loading) {
            check(System.nanoTime() < deadline) { "still loading" }
            Thread.sleep(10)
            main.scheduler.runCurrent()
        }
        main.scheduler.runCurrent()
    }

    private fun passSeconds(seconds: Int) {
        main.scheduler.advanceTimeBy(seconds * 1_000L)
        main.scheduler.runCurrent()
    }

    private fun register() {
        viewModel.switchMode(AuthMode.REGISTER)
        viewModel.onUsernameChange("magnus")
        viewModel.onEmailChange("magnus@example.com")
        viewModel.onPasswordChange(PASSWORD)
        viewModel.submit { authenticated++ }
        settle()
    }

    private fun signIn() {
        viewModel.onUsernameChange("magnus")
        viewModel.onPasswordChange(PASSWORD)
        viewModel.submit { authenticated++ }
        settle()
    }

    private fun enterCode(code: String) {
        viewModel.onCodeChange(code)
        viewModel.verify()
        settle()
    }

    @Test
    fun `registering opens the verify step and the code leads to login`() {
        register()
        assertEquals("magnus", ui.verifying)
        assertEquals(60, ui.resendWait)
        assertFalse(ui.verifyEnabled)

        enterCode("123 456")

        val sent = backend.requestsTo("/auth/verify").single().body!!.utf8()
        assertEquals("""{"username":"magnus","code":"123456"}""", sent)
        assertNull(ui.verifying)
        assertEquals(AuthMode.LOGIN, ui.mode)
        assertEquals("magnus", ui.username)
        assertNotNull(ui.info)
        assertEquals(0, authenticated)
    }

    @Test
    fun `a wrong code shows the server's message and stays on the step`() {
        register()
        answers["/auth/verify"] = problem(400, "INVALID_CODE", "That code is wrong or has expired.")

        enterCode("000000")

        assertEquals("magnus", ui.verifying)
        assertEquals("That code is wrong or has expired.", ui.formError)
    }

    @Test
    fun `a new code can be asked for once a minute`() {
        register()
        viewModel.resendCode()
        settle()
        assertEquals(0, backend.requestsTo("/auth/verify/resend").size)

        passSeconds(59)
        assertFalse(ui.resendEnabled)
        passSeconds(1)
        assertTrue(ui.resendEnabled)

        viewModel.resendCode()
        settle()
        assertEquals(1, backend.requestsTo("/auth/verify/resend").size)
        assertEquals(60, ui.resendWait)
    }

    @Test
    fun `logging in to an unverified account opens the same step`() {
        answers["/auth/login"] = problem(403, "ACCOUNT_NOT_VERIFIED", "Verify your email first.")
        signIn()

        assertEquals("magnus", ui.verifying)
        assertEquals("Verify your email first.", ui.formError)
        assertTrue(ui.resendEnabled)
        assertEquals("", ui.password)
        assertEquals(0, authenticated)
    }

    @Test
    fun `leaving the step and logging in again keeps the wait`() {
        register()
        passSeconds(10)
        viewModel.leaveVerify()
        assertNull(ui.verifying)

        answers["/auth/login"] = problem(403, "ACCOUNT_NOT_VERIFIED", "Verify your email first.")
        signIn()

        assertEquals("magnus", ui.verifying)
        assertEquals(50, ui.resendWait)
    }

    @Test
    fun `the step survives a restart with nothing secret saved`() {
        register()
        viewModel.onCodeChange("123456")

        assertEquals(listOf<Any?>("magnus"), savedState.keys().map { savedState.get<Any>(it) })
        assertEquals("magnus", AuthViewModel(backend.auth, savedState).uiState.verifying)

        viewModel.leaveVerify()
        assertNull(AuthViewModel(backend.auth, savedState).uiState.verifying)
    }

    @Test
    fun `other login refusals show the title and stay on the form`() {
        answers["/auth/login"] = problem(401, "BAD_CREDENTIALS", "Wrong username or password.")
        signIn()

        assertNull(ui.verifying)
        assertEquals("Wrong username or password.", ui.formError)
    }

    @Test
    fun `a good login goes in`() {
        answers["/auth/login"] = tokens("A1", "R1")
        signIn()

        assertEquals(1, authenticated)
        assertTrue(backend.auth.isLoggedIn)
    }

    @Test
    fun `the password rule is the backend's and is checked before sending`() {
        for (good in listOf("Abcdef1#", "Abcdef1#!", "Ab1#cdef")) {
            assertNull(good, AuthValidation.passwordPolicy(good))
        }
        for (bad in listOf("Abcde1#", "abcdef1#", "ABCDEF1#", "Abcdefg#", "Abcdef12", "Abcdef1!", "Abc def1#")) {
            assertNotNull(bad, AuthValidation.passwordPolicy(bad))
        }

        viewModel.switchMode(AuthMode.REGISTER)
        viewModel.onUsernameChange("magnus")
        viewModel.onEmailChange("magnus@example.com")
        viewModel.onPasswordChange("weak")
        viewModel.submit {}
        assertNotNull(ui.passwordError)
        assertEquals(0, backend.requests.size)
    }

    private companion object {
        const val PASSWORD = "Abcdef1#"
    }
}
