package dev.barrikeit.chess.api

import com.google.gson.JsonSyntaxException
import dev.barrikeit.chess.api.auth.AuthResult.Failure
import dev.barrikeit.chess.api.network.apiCall
import dev.barrikeit.chess.api.network.toFailure
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.Response

class ApiErrorsTest {

    private fun read(status: Int, body: String) =
        Response.error<Unit>(status, body.toResponseBody()).toFailure()

    @Test
    fun `a problem gives its title and code`() {
        assertEquals(
            Failure("Wrong username or password.", "BAD_CREDENTIALS"),
            read(
                401,
                """{"type":"about:blank","title":"Wrong username or password.","status":401,
                    "instance":"/auth/login","correlationId":"x","code":"BAD_CREDENTIALS"}""",
            ),
        )
    }

    @Test
    fun `a validation problem gives the message of each field`() {
        assertEquals(
            Failure("Enter a valid email.\nThe password is too short.", "VALIDATION"),
            read(
                400,
                """{"title":"Some fields are not valid.","status":400,"code":"VALIDATION","errors":[
                    {"field":"email","message":"Enter a valid email."},
                    {"field":"password","message":"The password is too short."}]}""",
            ),
        )
    }

    @Test
    fun `a validation problem without messages gives its title`() {
        val failure = read(400, """{"title":"Not valid.","code":"VALIDATION","errors":[{"field":"email"}]}""")
        assertEquals("Not valid.", failure.message)
    }

    @Test
    fun `the rate limit body gives its message`() {
        assertEquals(
            "Slow down.",
            read(429, """{"status":429,"error":"Too Many Requests","message":"Slow down."}""").message,
        )
    }

    @Test
    fun `a body that can't be read is never shown`() {
        for (body in listOf("", "<html>Secret1#</html>", "[\"Secret1#\"]", "\"Secret1#\"", "{\"title\":\"\",\"rejected\":\"Secret1#\"}")) {
            for (status in listOf(400, 401, 403, 404, 409, 429, 500, 503)) {
                val message = read(status, body).message
                assertFalse(message.isBlank())
                assertFalse(message, message.contains("Secret1#") || message.contains('{') || message.contains('<'))
            }
        }
    }

    @Test
    fun `an unexpected exception is not shown`() {
        val result = apiCall<Unit> { throw JsonSyntaxException("Expected BEGIN_OBJECT but was Secret1#") }
        assertEquals(Failure("Something went wrong. Try again."), result)
    }
}
