package dev.barrikeit.chess.api.network

import com.google.gson.Gson
import dev.barrikeit.chess.api.auth.ApiResponse
import dev.barrikeit.chess.api.auth.AuthResult
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/** `code` values of the backend's errors that the app acts on. */
object ErrorCode {
    const val VALIDATION = "VALIDATION"
    const val ACCOUNT_NOT_VERIFIED = "ACCOUNT_NOT_VERIFIED"
}

/** The parts of the backend's `application/problem+json` the app reads. A 429 has [message] instead of [title]. */
private data class ProblemResponse(
    val title: String? = null,
    val code: String? = null,
    val errors: List<FieldProblem?>? = null,
    val message: String? = null,
)

private data class FieldProblem(val message: String? = null)

/** A refusal from the server, already turned into something to show. */
class ApiException(val failure: AuthResult.Failure) : Exception(failure.message)

/** The session couldn't be renewed right now, though it may still be good. [message] can be shown. */
class RenewalException(override val message: String) : IOException(message)

private val gson = Gson()

/** Reads a failed response. The raw body is never shown: it may repeat what the user typed. */
fun Response<*>.toFailure(): AuthResult.Failure {
    val problem = runCatching {
        gson.fromJson(errorBody()?.string(), ProblemResponse::class.java)
    }.getOrNull()
    val fieldMessages = problem?.errors.orEmpty()
        .mapNotNull { it?.message?.takeIf(String::isNotBlank) }
        .distinct()
        .joinToString("\n")
        .takeIf { problem?.code == ErrorCode.VALIDATION }
    val message = listOf(fieldMessages, problem?.title, problem?.message)
        .firstOrNull { !it.isNullOrBlank() }
        ?: defaultMessageFor(code())
    return AuthResult.Failure(message, problem?.code)
}

private fun defaultMessageFor(status: Int): String = when (status) {
    400 -> "The server didn't accept that. Check it and try again."
    401 -> "Your session has expired. Sign in again."
    403 -> "You're not allowed to do that."
    404 -> "That couldn't be found."
    429 -> "Too many attempts. Wait a minute and try again."
    in 500..599 -> "The server had a problem. Try again in a moment."
    else -> "Request failed ($status)"
}

/** The payload of a successful response, or an [ApiException] carrying the server's message. */
fun <T> Response<ApiResponse<T>>.content(): T? {
    orThrow()
    return body()?.content
}

/** Throws an [ApiException] carrying the server's message unless the call succeeded. */
fun Response<*>.orThrow() {
    if (!isSuccessful) throw ApiException(toFailure())
}

/** Runs [block], turning whatever goes wrong into a message to show. */
inline fun <T> apiCall(block: () -> T): AuthResult<T> =
    try {
        AuthResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        e.failure
    } catch (e: RenewalException) {
        AuthResult.Failure(e.message)
    } catch (e: IOException) {
        AuthResult.Failure("Can't reach the server. Check your connection.")
    } catch (e: Exception) {
        AuthResult.Failure("Something went wrong. Try again.")
    }
