package dev.barrikeit.chess.api.auth

import android.content.Context
import android.content.SharedPreferences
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
class TokenStore(private val prefs: SharedPreferences) {

    @Inject
    constructor(@ApplicationContext context: Context) :
            this(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE))

    val accessToken: String? get() = prefs.getString(KEY_ACCESS, null)

    val refreshToken: String? get() = prefs.getString(KEY_REFRESH, null)

    /** Username of the signed-in account (null for guests). Used to fetch the user profile. */
    val username: String? get() = prefs.getString(KEY_USERNAME, null)

    /** The access token this session used before its last renewal. */
    private var replacedAccess: String? = null

    /** True when the user chose to continue without an account (local-only session). */
    val isGuest: Boolean get() = prefs.getBoolean(KEY_GUEST, false)

    /** A session exists if we hold an access token or the user opted into guest mode. */
    val isLoggedIn: Boolean get() = !accessToken.isNullOrBlank() || isGuest

    /** Starts a session for [username]. */
    @Synchronized
    fun save(access: String, refresh: String, username: String) {
        replacedAccess = null
        prefs.edit()
            .putString(KEY_ACCESS, access)
            .putString(KEY_REFRESH, refresh)
            .putString(KEY_USERNAME, username)
            .putBoolean(KEY_GUEST, false)
            .apply()
    }

    /**
     * Puts a new pair in place of the one with [oldAccess], keeping the username. Does nothing and
     * returns false if that is no longer the current pair (signed out, or in as someone else).
     */
    @Synchronized
    fun replace(oldAccess: String, access: String, refresh: String): Boolean {
        if (accessToken != oldAccess) return false
        replacedAccess = oldAccess
        prefs.edit().putString(KEY_ACCESS, access).putString(KEY_REFRESH, refresh).apply()
        return true
    }

    /** The current access token, if it took the place of [oldAccess] in the same session. */
    @Synchronized
    fun replacementFor(oldAccess: String): String? = accessToken.takeIf { replacedAccess == oldAccess }

    /** Clears the session if [access] is still its token. Returns whether it did. */
    @Synchronized
    fun clearIf(access: String): Boolean {
        if (accessToken != access) return false
        clear()
        return true
    }

    @Synchronized
    fun setGuest() {
        replacedAccess = null
        prefs.edit()
            .remove(KEY_ACCESS)
            .remove(KEY_REFRESH)
            .remove(KEY_USERNAME)
            .putBoolean(KEY_GUEST, true)
            .apply()
    }

    @Synchronized
    fun clear() {
        replacedAccess = null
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
