package dev.barrikeit.chess.ui.settings.auth

/**
 * Client-side validation that mirrors the backend bean-validation constraints so the user
 * gets immediate feedback instead of a round-trip 400. Keep these in sync with:
 *   - `@Alphanumeric` username  -> ^[a-zA-Z0-9]*$
 *   - `@Email` email
 *   - `@Password` password      -> ≥8 chars, upper + lower + digit + one of @#$%^&+=, no spaces
 */
object AuthValidation {

    private val USERNAME_REGEX = Regex("^[a-zA-Z0-9]+$")
    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val PASSWORD_REGEX =
        Regex("^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#\$%^&+=])(?=\\S+\$).{8,}$")

    fun usernameError(value: String): String? = when {
        value.isBlank() -> "Username is required"
        !USERNAME_REGEX.matches(value) -> "Only letters and numbers allowed"
        else -> null
    }

    fun emailError(value: String): String? = when {
        value.isBlank() -> "Email is required"
        !EMAIL_REGEX.matches(value) -> "Enter a valid email"
        else -> null
    }

    /** Used for login, where we only know the field must be non-empty. */
    fun passwordRequired(value: String): String? =
        if (value.isBlank()) "Password is required" else null

    /** Used for registration, enforcing the full backend password policy. */
    fun passwordPolicy(value: String): String? = when {
        value.isBlank() -> "Password is required"
        !PASSWORD_REGEX.matches(value) ->
            "Min 8 chars with upper, lower, a number and one of @#\$%^&+=, no spaces"

        else -> null
    }
}
