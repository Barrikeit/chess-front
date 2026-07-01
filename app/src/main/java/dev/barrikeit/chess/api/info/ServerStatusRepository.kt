package dev.barrikeit.chess.api.info

import dev.barrikeit.chess.api.network.BackendConfig
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Reachability + version info for a single backend module. */
data class ServerStatus(
    val label: String,
    val url: String,
    val online: Boolean,
    val version: VersionResponse? = null,
    val error: String? = null,
)

/** Queries the public `/version` endpoint of both backend servers to report their status. */
@Singleton
class ServerStatusRepository @Inject constructor(
    private val api: VersionApi,
) {
    suspend fun restStatus(): ServerStatus =
        fetch("REST server (generic-rest)", BackendConfig.REST_VERSION_URL)

    suspend fun wsStatus(): ServerStatus =
        fetch("WebSocket server (generic-ws)", BackendConfig.WS_VERSION_URL)

    private suspend fun fetch(label: String, url: String): ServerStatus =
        try {
            val response = api.version(url)
            if (response.isSuccessful) {
                ServerStatus(label, url, online = true, version = response.body()?.content)
            } else {
                ServerStatus(label, url, online = false, error = "HTTP ${response.code()}")
            }
        } catch (e: IOException) {
            ServerStatus(label, url, online = false, error = "Unreachable")
        } catch (e: Exception) {
            ServerStatus(label, url, online = false, error = e.message ?: "Error")
        }
}
