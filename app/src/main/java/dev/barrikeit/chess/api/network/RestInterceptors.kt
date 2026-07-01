package dev.barrikeit.chess.api.network

import dev.barrikeit.chess.api.auth.TokenStore
import okhttp3.Interceptor
import okhttp3.Response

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
