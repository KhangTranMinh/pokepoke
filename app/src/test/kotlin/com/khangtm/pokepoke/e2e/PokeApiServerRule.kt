package com.khangtm.pokepoke.e2e

import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource

/**
 * MockWebServer that plays PokeAPI with the real-shaped JSON samples of `:business:data`
 * (`business/data/src/test/resources`). Unknown paths are 404. Must run before the Hilt rule: the Hilt test module
 * reads [baseUrl] when the singleton component is built.
 */
class PokeApiServerRule : ExternalResource() {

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
            path == "/pokemon" ->
                // Only the first page has items; later pages are empty so "reach end" does not duplicate them.
                if (url.queryParameter("offset") == "0") sample("pokemon_list.json") else EMPTY_PAGE
            else -> ROUTES[path]?.let(::sample)
        } ?: return MockResponse.Builder().code(404).body("{}").build()
        return MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build()
    }

    companion object {
        private val EMPTY_PAGE = """{"count":1302,"next":null,"previous":null,"results":[]}"""

        private val ROUTES = mapOf(
            "/pokemon/1" to "pokemon_1.json",
            "/pokemon/25" to "pokemon_25.json",
            "/pokemon-species/1" to "species_1.json",
            "/pokemon-species/25" to "species_25.json",
            "/evolution-chain/1" to "evolution_chain_1.json",
            "/evolution-chain/10" to "evolution_chain_10.json",
        )

        @Volatile
        private var current: MockWebServer? = null

        val baseUrl: String
            get() = checkNotNull(current) { "PokeApiServerRule must be a rule of the test" }.url("/").toString()

        /** Gradle runs unit tests with the module directory as the working directory. */
        private fun sample(name: String): String =
            File("../business/data/src/test/resources/$name").readText()
    }
}
