package dev.barrikeit.chess.api.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.barrikeit.chess.api.auth.AuthApi
import dev.barrikeit.chess.api.auth.AuthRepository
import dev.barrikeit.chess.api.auth.TokenStore
import dev.barrikeit.chess.api.challenge.ChallengeApi
import dev.barrikeit.chess.api.info.VersionApi
import dev.barrikeit.chess.api.user.UserApi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import timber.log.Timber
import javax.inject.Singleton

/** Dependency wiring for the REST connection to generic-rest (port 9891). */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(tokenStore: TokenStore, auth: AuthRepository): OkHttpClient =
        baseClient()
            // Authorization: Bearer <token> — added automatically when a session token is stored.
            .addInterceptor(AuthInterceptor(tokenStore))
            // Renews an expired session and repeats the call.
            .authenticator(SessionAuthenticator(auth))
            .build()

    /** What every REST client needs. Each has its own dispatcher: see [provideAuthApi]. */
    private fun baseClient(): OkHttpClient.Builder =
        OkHttpClient.Builder()
            // app-called-service: generic-rest — required on every request by the backend.
            .addInterceptor(AppHeaderInterceptor(BackendConfig.APP_NAME_REST))
            // Method, address and status only: headers and bodies carry passwords and tokens.
            // Timber has no logger in release builds, so nothing is written there.
            .addInterceptor(
                HttpLoggingInterceptor { Timber.tag("Http").d(it) }
                    .setLevel(HttpLoggingInterceptor.Level.BASIC),
            )

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(BackendConfig.REST_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideAuthApi(): AuthApi = authApi(BackendConfig.REST_BASE_URL)

    /**
     * The `/auth` calls don't send the access token and are never repeated. Their client must not
     * share its dispatcher with the main one: calls waiting for a refresh would fill it, and the
     * refresh itself could never start.
     */
    internal fun authApi(baseUrl: String): AuthApi =
        provideRetrofit(baseClient().build()).newBuilder().baseUrl(baseUrl).build()
            .create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi = retrofit.create(UserApi::class.java)

    @Provides
    @Singleton
    fun provideChallengeApi(retrofit: Retrofit): ChallengeApi = retrofit.create(ChallengeApi::class.java)

    @Provides
    @Singleton
    fun provideVersionApi(retrofit: Retrofit): VersionApi = retrofit.create(VersionApi::class.java)
}
