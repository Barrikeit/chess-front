package dev.barrikeit.chess.api.network

import dev.barrikeit.chess.api.auth.AuthRepository
import dev.barrikeit.chess.api.auth.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Adds the application-identity header (`app-called-service: generic-rest`) to every REST request.
 * The backend's `AppHeaderValidatorFilter` rejects non-public requests that lack it (the `/auth`
 * endpoints included), so it must be present on all calls.
 */
class AppHeaderInterceptor(
    private val appName: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header(BackendConfig.APP_HEADER_NAME, appName)
            .build()
        return chain.proceed(request)
    }
}

/**
 * Attaches `Authorization: Bearer <accessToken>` when a token is stored, unless the request already
 * carries an Authorization header (e.g. an explicit one set on a specific call). Guest sessions and
 * the initial login/register have no token, so nothing is added there.
 */
class AuthInterceptor(
    private val tokenStore: TokenStore,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenStore.accessToken
        if (token.isNullOrBlank() || original.header(BackendConfig.HEADER_AUTHORIZATION) != null) {
            return chain.proceed(original)
        }
        val request = original.newBuilder()
            .header(BackendConfig.HEADER_AUTHORIZATION, BackendConfig.BEARER_PREFIX + token)
            .build()
        return chain.proceed(request)
    }
}

/**
 * When the server refuses the access token (401), renews the session and repeats the call once with
 * the new token. Calls sent without a token (guests) are left alone.
 */
class SessionAuthenticator(
    private val auth: AuthRepository,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse?.code == 401) return null
        val rejected = response.request.header(BackendConfig.HEADER_AUTHORIZATION)
            ?.removePrefix(BackendConfig.BEARER_PREFIX)
            ?: return null
        // OkHttp calls this on one of its own threads, which waits for the answer anyway.
        val token = runBlocking { auth.renew(rejected) } ?: return null
        return response.request.newBuilder()
            .header(BackendConfig.HEADER_AUTHORIZATION, BackendConfig.BEARER_PREFIX + token)
            .build()
    }
}
