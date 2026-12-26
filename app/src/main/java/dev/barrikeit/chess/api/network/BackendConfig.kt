package dev.barrikeit.chess.api.network

/**
 * Connection settings and header conventions for the two backend modules.
 *
 * The backend (generic-multimodule, dev profile) exposes two servers:
 *  - chess-rest : REST API + auth, port 9891, context-path /chess-rest, api-path /api/v1
 *  - chess-ws   : STOMP-over-WebSocket, port 9892, context-path /chess-ws, api-path /api/v1
 *
 * Both servers protect every non-public request with a custom application-identity header
 * (`AppHeaderValidatorFilter` on REST, `AppHeaderValidatorInterceptor` on WS). The header NAME is
 * shared but the expected VALUE differs per module — REST expects `chess-rest`, WS expects
 * `chess-ws` — so they are kept as separate constants here.
 *
 * `10.0.2.2` is the host machine as seen from the Android emulator; swap for your LAN IP on a
 * physical device.
 */
object BackendConfig {

    private const val HOST = "10.0.2.2"

    // --- REST (chess-rest) ---
    const val REST_BASE_URL = "http://$HOST:9891/chess-rest/api/v1/"

    // --- WebSocket (chess-ws) — raw STOMP endpoint, SockJS is NOT enabled on the backend ---
    const val WS_URL = "ws://$HOST:9892/chess-ws/api/v1/ws"

    // --- Public /version endpoints (one per server, used for the server-status page) ---
    const val REST_VERSION_URL = "${REST_BASE_URL}version"
    const val WS_VERSION_URL = "http://$HOST:9892/chess-ws/api/v1/version"

    // --- Application-identity header (same name, different value per module) ---
    const val APP_HEADER_NAME = "app-called-service"
    const val APP_NAME_REST = "chess-rest"
    const val APP_NAME_WS = "chess-ws"

    // --- Auth headers ---
    const val HEADER_AUTHORIZATION = "Authorization"
    const val BEARER_PREFIX = "Bearer "
    const val HEADER_REFRESH_TOKEN = "refresh-token"

    // --- STOMP destinations ---
    const val STOMP_APP_PREFIX = "/app"       // client -> server (@MessageMapping)
    const val STOMP_TOPIC_PREFIX = "/topic"   // broadcast subscriptions
    const val STOMP_QUEUE_PREFIX = "/queue"   // point-to-point subscriptions
    const val STOMP_USER_PREFIX = "/user"     // per-user destinations
}
