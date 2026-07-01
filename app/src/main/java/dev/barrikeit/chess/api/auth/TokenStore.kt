package dev.barrikeit.chess.api.auth

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persists the JWT access/refresh tokens between app launches.
 *
 * NOTE: this uses plain [android.content.SharedPreferences]. For production these tokens
 * should be kept in EncryptedSharedPreferences (androidx.security:security-crypto) or the
 * Android Keystore — left as a follow-up to avoid pulling in extra dependencies here.
 */
@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS, null)
        private set(value) = prefs.edit().putString(KEY_ACCESS, value).apply()

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH, null)
        private set(value) = prefs.edit().putString(KEY_REFRESH, value).apply()

    /** Username of the signed-in account (null for guests). Used to fetch the user profile. */
    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)
        private set(value) = prefs.edit().putString(KEY_USERNAME, value).apply()

    /** True when the user chose to continue without an account (local-only session). */
    val isGuest: Boolean get() = prefs.getBoolean(KEY_GUEST, false)

    /** A session exists if we hold an access token or the user opted into guest mode. */
    val isLoggedIn: Boolean get() = !accessToken.isNullOrBlank() || isGuest

    fun save(access: String?, refresh: String?, username: String? = this.username) {
        accessToken = access
        refreshToken = refresh
        this.username = username
        prefs.edit().putBoolean(KEY_GUEST, false).apply()
    }

    fun setGuest() {
        prefs.edit()
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_USERNAME)
            .putBoolean(KEY_GUEST, true)
            .apply()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_USERNAME)
            .remove(KEY_GUEST)
            .apply()
    }

    private companion object {
        const val PREFS = "auth_prefs"
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_USERNAME = "username"
        const val KEY_GUEST = "is_guest"
    }
}
