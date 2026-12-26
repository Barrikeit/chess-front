package dev.barrikeit.chess.api

import android.content.SharedPreferences
import dev.barrikeit.chess.api.auth.AuthRepository
import dev.barrikeit.chess.api.auth.TokenStore
import dev.barrikeit.chess.api.network.NetworkModule
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import retrofit2.Retrofit
import java.util.concurrent.CopyOnWriteArrayList

/** The app's real network code, wired as in [NetworkModule], talking to a local server. */
class FakeBackend(private val answer: (RecordedRequest) -> MockResponse) {
    val requests = CopyOnWriteArrayList<RecordedRequest>()
    val server = MockWebServer().apply {
        dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                return answer(request)
            }
        }
        start()
    }
    private val baseUrl = server.url("/").toString()

    val tokenStore = TokenStore(FakePreferences())
    val auth = AuthRepository(NetworkModule.authApi(baseUrl), tokenStore)
    val retrofit: Retrofit =
        NetworkModule.provideRetrofit(NetworkModule.provideOkHttpClient(tokenStore, auth))
            .newBuilder().baseUrl(baseUrl).build()

    fun requestsTo(path: String) = requests.filter { it.url.encodedPath == path }

    fun close() = server.close()
}

val RecordedRequest.path: String get() = url.encodedPath
val RecordedRequest.bearer: String? get() = headers["Authorization"]?.removePrefix("Bearer ")

fun json(status: Int, body: String = """{"status":"OK"}""") =
    MockResponse.Builder().code(status).body(body).build()

fun problem(status: Int, code: String, title: String, extra: String = "") = MockResponse.Builder()
    .code(status)
    .setHeader("Content-Type", "application/problem+json")
    .body("""{"type":"about:blank","title":"$title","status":$status,"code":"$code"$extra}""")
    .build()

fun tokens(access: String, refresh: String) = json(
    200,
    """{"status":"OK","content":{"token":"$access","refreshToken":"$refresh","expireAt":1766750000000,"expireRefreshAt":1769342000000}}""",
)

/** In-memory preferences: enough of the interface for [TokenStore]. */
class FakePreferences : SharedPreferences {
    private val values = java.util.concurrent.ConcurrentHashMap<String, Any>()

    override fun getAll(): Map<String, *> = values
    override fun getString(key: String, defValue: String?) = values[key] as String? ?: defValue
    override fun getBoolean(key: String, defValue: Boolean) = values[key] as Boolean? ?: defValue
    override fun contains(key: String) = values.containsKey(key)
    override fun getStringSet(key: String, defValues: Set<String>?) = throw UnsupportedOperationException()
    override fun getInt(key: String, defValue: Int) = throw UnsupportedOperationException()
    override fun getLong(key: String, defValue: Long) = throw UnsupportedOperationException()
    override fun getFloat(key: String, defValue: Float) = throw UnsupportedOperationException()
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = Unit

    override fun edit() = object : SharedPreferences.Editor {
        private val changes = LinkedHashMap<String, Any?>()
        override fun putString(key: String, value: String?) = apply { changes[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value }
        override fun remove(key: String) = apply { changes[key] = null }
        override fun putStringSet(key: String, value: Set<String>?) = throw UnsupportedOperationException()
        override fun putInt(key: String, value: Int) = throw UnsupportedOperationException()
        override fun putLong(key: String, value: Long) = throw UnsupportedOperationException()
        override fun putFloat(key: String, value: Float) = throw UnsupportedOperationException()
        override fun clear() = throw UnsupportedOperationException()
        override fun commit(): Boolean = true.also { apply() }
        override fun apply() =
            changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
    }
}
