package com.khangtm.pokepoke.e2e

import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource

/**
 * MockWebServer that plays the Pokepoke backend with the real backend JSON samples of `:business:data`
 * (`business/data/src/test/resources`). Unknown paths are 404. Must run before the Hilt rule: the Hilt test module
 * reads [baseUrl] when the singleton component is built.
 */
class BackendServerRule : ExternalResource() {

    private lateinit var server: MockWebServer

    /** Paths (with query) the app asked for, in order. */
    val requests: MutableList<String> = CopyOnWriteArrayList()

    /** Same requests with the method in front (`PUT /v1/me/favourites/25`). */
    val calls: MutableList<String> = CopyOnWriteArrayList()

    /**
     * The signed-in user's favourites on the "server", newest first (T25d): `GET v1/me/favourites` reads it, `PUT` /
     * `DELETE v1/me/favourites/{id}` change it. Only ids with a sample in [FAVOURITE_ITEMS] can be listed.
     */
    val favouriteIds: MutableList<Int> = CopyOnWriteArrayList()

    override fun before() {
        requests.clear()
        calls.clear()
        favouriteIds.clear()
        server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requests += request.target
                    calls += "${request.method} ${request.target}"
                    return respond(request)
                }
            }
            start()
        }
        current = server
    }

    override fun after() {
        server.close()
    }

    private fun respond(request: RecordedRequest): MockResponse {
        val url = request.url
        val path = url.encodedPath
        if (path == "/v1/me" || path.startsWith("/v1/me/")) return respondMe(request)
        when (path) {
            "/v1/auth/google" -> return MockResponse.Builder().code(200).addHeader("Content-Type", "application/json")
                .body(LOGIN_RESULT).build()
            "/v1/auth/logout" -> return MockResponse.Builder().code(204).build()
        }
        val body = when {
            path == "/v1/pokemon" ->
                // Only the first page has items; later pages are empty so "reach end" does not duplicate them.
                if (url.queryParameter("offset") == "0") sample("backend_list.json") else EMPTY_PAGE
            else -> ROUTES[path]?.let(::sample)
        } ?: return MockResponse.Builder().code(404).body("{}").build()
        return MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build()
    }

    /** `v1/me` endpoints need the Bearer token, like the real backend (api.md §1): without one it is `401 unauthorized`. */
    private fun respondMe(request: RecordedRequest): MockResponse {
        if (request.headers["Authorization"]?.startsWith("Bearer ") != true) {
            return MockResponse.Builder().code(401).body("""{"error":{"code":"unauthorized","message":"x","requestId":"r"}}""").build()
        }
        val path = request.url.encodedPath
        if (path == "/v1/me") {
            return MockResponse.Builder().code(200).addHeader("Content-Type", "application/json")
                .body("""{"id":"0190d0f2-aaaa","email":"ash@example.com","displayName":"Ash","emailVerified":true}""").build()
        }
        if (path == "/v1/me/favourites") {
            val items = favouriteIds.joinToString(",") { id ->
                """{"pokemon":${FAVOURITE_ITEMS.getValue(id)},"addedAt":"2026-12-0${favouriteIds.size - favouriteIds.indexOf(id)}T08:00:00Z"}"""
            }
            return MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body("""{"items":[$items]}""").build()
        }
        val id = path.removePrefix("/v1/me/favourites/").toIntOrNull() ?: return MockResponse.Builder().code(404).body("{}").build()
        when (request.method) {
            "PUT" -> if (id !in favouriteIds) favouriteIds.add(0, id)
            "DELETE" -> favouriteIds.remove(id)
        }
        return MockResponse.Builder().code(204).build()
    }

    companion object {
        /** `PokemonItem`s of the backend (api.md §2; the same as in the samples of `:business:data`). */
        private val FAVOURITE_ITEMS = mapOf(
            1 to """{"id":1,"name":"bulbasaur","imageUrl":"https://pokepoke-dev.duckdns.org/images/artwork/1.png","thumbnailUrl":"https://pokepoke-dev.duckdns.org/images/thumb/1.png","types":["grass","poison"]}""",
            25 to """{"id":25,"name":"pikachu","imageUrl":"https://pokepoke-dev.duckdns.org/images/artwork/25.png","thumbnailUrl":"https://pokepoke-dev.duckdns.org/images/thumb/25.png","types":["electric"]}""",
        )

        /** `LoginResult` as in the backend `docs/api.md` §2. */
        private val LOGIN_RESULT = """
            {"status":"authenticated",
             "session":{"token":"q8V-e2e-token","expiresAt":"2027-01-30T08:00:00Z"},
             "user":{"id":"0190d0f2-aaaa","email":"ash@example.com","emailVerified":true,"displayName":"Ash",
                     "hasPassword":false,"linkedProviders":["google"],"twoFactorEnabled":false,"createdAt":"2026-12-01T08:00:00Z"}}
        """.trimIndent()

        private val EMPTY_PAGE = """{"offset":20,"limit":20,"total":1351,"items":[]}"""

        /** Any search query gets the `pikahcu` sample (the real response of the backend). */
        private val ROUTES = mapOf(
            "/v1/pokemon/1" to "backend_detail_1.json",
            "/v1/pokemon/25" to "backend_detail_25.json",
            "/v1/pokemon/search" to "backend_search_pikahcu.json",
        )

        @Volatile
        private var current: MockWebServer? = null

        val baseUrl: String
            get() = checkNotNull(current) { "BackendServerRule must be a rule of the test" }.url("/").toString()

        /** Gradle runs unit tests with the module directory as the working directory. */
        private fun sample(name: String): String =
            File("../business/data/src/test/resources/$name").readText()
    }
}
