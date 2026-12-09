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

    override fun before() {
        requests.clear()
        server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    requests += request.target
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
        val body = when {
            path == "/v1/pokemon" ->
                // Only the first page has items; later pages are empty so "reach end" does not duplicate them.
                if (url.queryParameter("offset") == "0") sample("backend_list.json") else EMPTY_PAGE
            else -> ROUTES[path]?.let(::sample)
        } ?: return MockResponse.Builder().code(404).body("{}").build()
        return MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build()
    }

    companion object {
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
