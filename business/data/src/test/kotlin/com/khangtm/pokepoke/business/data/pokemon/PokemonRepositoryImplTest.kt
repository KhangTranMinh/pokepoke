package com.khangtm.pokepoke.business.data.pokemon

import com.khangtm.pokepoke.business.data.network.BackendErrorCodeParser
import com.khangtm.pokepoke.business.data.pokemon.db.PokemonDatabase
import com.khangtm.pokepoke.business.domain.pokemon.PokemonFixtures
import com.khangtm.pokepoke.business.domain.pokemon.PokemonRepository
import com.khangtm.pokepoke.business.domain.pokemon.PokemonSummary
import com.khangtm.pokepoke.core.common.DataError
import com.khangtm.pokepoke.core.common.DataResult
import com.khangtm.pokepoke.core.connectivity.FakeNetworkMonitor
import com.khangtm.pokepoke.core.network.create
import com.khangtm.pokepoke.core.network.createTestApiServiceFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Interceptor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.SocketTimeoutException

/** Serves canned responses by path; unknown paths are 404. */
private class RouteDispatcher : Dispatcher() {
    private val routes = mutableMapOf<String, Pair<Int, String>>()
    val paths = mutableListOf<String>()

    fun json(path: String, resource: String) {
        routes[path] = 200 to PokemonJsonSamples.text(resource)
    }

    fun respond(path: String, code: Int, body: String = "") {
        routes[path] = code to body
    }

    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.url.encodedPath
        paths += path
        val (code, body) = routes[path] ?: (404 to "")
        return MockResponse.Builder().code(code).body(body).build()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PokemonRepositoryImplTest {

    private lateinit var server: MockWebServer
    private lateinit var routes: RouteDispatcher
    private lateinit var database: PokemonDatabase
    private val monitor = FakeNetworkMonitor(online = true)
    private var interceptors: Set<Interceptor> = emptySet()

    private val success = DataResult.Success(Unit)

    @Before
    fun setUp() {
        routes = RouteDispatcher()
        server = MockWebServer().apply {
            dispatcher = routes
            start()
        }
        database = createInMemoryDatabase()
    }

    @After
    fun tearDown() {
        database.close()
        server.close()
    }

    private fun repository(): PokemonRepositoryImpl {
        val factory = createTestApiServiceFactory(server.url("/").toString(), interceptors)
        return PokemonRepositoryImpl(factory.create<PokemonApi>(), database.pokemonDao(), monitor, BackendErrorCodeParser(), UnconfinedTestDispatcher())
    }

    private fun <T> DataResult<T>.value(): T = when (this) {
        is DataResult.Success -> value
        is DataResult.Failure -> throw AssertionError("Expected Success but was $error")
    }

    private fun failure(error: DataError) = DataResult.Failure(error)

    private suspend fun assertNothingStored(repository: PokemonRepository) {
        assertEquals(emptyList<PokemonSummary>(), repository.observeList(100).first().value())
        assertEquals(null, repository.observeTotalCount().first().value())
        assertEquals(failure(DataError.NotFound), repository.observeDetail(1).first())
        assertEquals(emptyList<PokemonSummary>(), repository.observeSearchLocal("a", 100).first().value())
    }

    // ---- refreshPage

    @Test
    fun `refreshPage saves the page with positions and the total count`() = runTest {
        routes.json("/v1/pokemon", "backend_list.json")
        val repository = repository()

        assertEquals(success, repository.refreshPage(offset = 0, limit = 20))

        val stored = repository.observeList(100).first().value()
        assertEquals(20, stored.size)
        assertEquals(listOf(PokemonFixtures.bulbasaur, PokemonFixtures.ivysaur, PokemonFixtures.venusaur), stored.take(3))
        assertEquals(1351, repository.observeTotalCount().first().value())
        assertEquals("offset=0&limit=20", server.takeRequest().url.query)
    }

    @Test
    fun `refreshPage at an offset assigns positions from the offset`() = runTest {
        routes.json("/v1/pokemon", "backend_list.json")
        val repository = repository()
        database.pokemonDao().saveList(listOf(PokemonFixtures.pikachu.toEntity()), 0, 1351)

        repository.refreshPage(offset = 20, limit = 20)

        val ids = repository.observeList(100).first().value().map { it.id }
        assertEquals(listOf(25) + (1..20), ids)
        assertEquals("offset=20&limit=20", server.takeRequest().url.query)
    }

    @Test
    fun `refreshPage keeps a stored detail`() = runTest {
        val dao = database.pokemonDao()
        dao.saveDetail(
            PokemonFixtures.bulbasaur.toEntity(),
            PokemonFixtures.bulbasaurDetail.toEntity(PokemonJsonCodec(), updatedAt = 1),
        )
        routes.json("/v1/pokemon", "backend_list.json")
        val repository = repository()

        assertEquals(success, repository.refreshPage(0, 20))

        assertEquals(PokemonFixtures.bulbasaur, repository.observeList(1).first().value().single())
        assertEquals(PokemonFixtures.bulbasaurDetail, repository.observeDetail(1).first().value())
    }

    // ---- refreshSearch

    @Test
    fun `refreshSearch saves every result without a list position and returns the ids in rank order`() = runTest {
        routes.json("/v1/pokemon/search", "backend_search_pikahcu.json")
        val repository = repository()

        val ids = repository.refreshSearch("pikahcu").value()

        assertEquals(14, ids.size)
        assertEquals(listOf(25, 10083, 10199), ids.take(3))
        val request = server.takeRequest()
        assertEquals("q=pikahcu&limit=20", request.url.query)
        val stored = repository.observeSummaries(ids).first().value()
        assertEquals(ids, stored.map { it.id })
        assertEquals(PokemonFixtures.pikachu, stored.first())
        assertEquals(emptyList<PokemonSummary>(), repository.observeList(10).first().value())
    }

    @Test
    fun `refreshSearch keeps the list position and the detail`() = runTest {
        val dao = database.pokemonDao()
        dao.saveList(listOf(PokemonFixtures.pikachu.toEntity(), PokemonFixtures.raichu.toEntity()), 0, 2)
        dao.saveDetail(
            PokemonFixtures.pikachu.toEntity(),
            PokemonFixtures.pikachuDetail.toEntity(PokemonJsonCodec(), updatedAt = 1),
        )
        routes.json("/v1/pokemon/search", "backend_search_pikahcu.json")
        val repository = repository()

        repository.refreshSearch("pikahcu").value()

        assertEquals(listOf(PokemonFixtures.pikachu, PokemonFixtures.raichu), repository.observeList(10).first().value())
        assertEquals(PokemonFixtures.pikachuDetail, repository.observeDetail(25).first().value())
    }

    @Test
    fun `refreshSearch with no results returns an empty list`() = runTest {
        routes.respond("/v1/pokemon/search", 200, """{"query":"zzzz","items":[]}""")
        val repository = repository()
        assertEquals(DataResult.Success(emptyList<Int>()), repository.refreshSearch("zzzz"))
        assertNothingStored(repository)
    }

    @Test
    fun `refreshSearch of a query the backend rejects is Http 400 with its code`() = runTest {
        routes.respond(
            "/v1/pokemon/search", 400,
            """{"error":{"code":"invalid_parameter","message":"q must be 1 to 50 characters","requestId":"r"}}""",
        )
        assertEquals(failure(DataError.Network.Http(400, "invalid_parameter")), repository().refreshSearch("a b"))
    }

    // ---- observeSearchLocal

    @Test
    fun `observeSearchLocal finds a cached pokemon by part of the name or by id`() = runTest {
        val repository = repository()
        routes.json("/v1/pokemon", "backend_list.json")
        repository.refreshPage(0, 20)

        assertEquals(listOf(PokemonFixtures.ivysaur), repository.observeSearchLocal("ivy", 10).first().value())
        assertEquals(listOf(PokemonFixtures.ivysaur), repository.observeSearchLocal("2", 10).first().value().filter { it.id == 2 })
        assertEquals(3, repository.observeSearchLocal("saur", 10).first().value().size)
    }

    // ---- refreshDetail

    @Test
    fun `refreshDetail is a single request and saves the detail`() = runTest {
        routes.json("/v1/pokemon/1", "backend_detail_1.json")
        val repository = repository()

        assertEquals(success, repository.refreshDetail(1))

        assertEquals(listOf("/v1/pokemon/1"), routes.paths)
        assertEquals(PokemonFixtures.bulbasaurDetail, repository.observeDetail(1).first().value())
    }

    @Test
    fun `refreshDetail does not change the list position and does not add the pokemon to the list`() = runTest {
        routes.json("/v1/pokemon/1", "backend_detail_1.json")
        val repository = repository()
        database.pokemonDao().saveList(listOf(PokemonFixtures.bulbasaur, PokemonFixtures.ivysaur).map { it.toEntity() }, 0, 2)

        repository.refreshDetail(1)

        assertEquals(listOf(PokemonFixtures.bulbasaur, PokemonFixtures.ivysaur), repository.observeList(10).first().value())
    }

    @Test
    fun `refreshDetail of a pokemon outside the list does not give it a list position`() = runTest {
        routes.json("/v1/pokemon/25", "backend_detail_25.json")
        val repository = repository()

        assertEquals(success, repository.refreshDetail(25))

        assertEquals(emptyList<PokemonSummary>(), repository.observeList(10).first().value())
        val detail = repository.observeDetail(25).first().value()
        assertEquals(PokemonFixtures.pikachu, detail.summary)
        assertEquals("pichu", detail.evolutionChain.pokemon.name)
    }

    @Test
    fun `refreshDetail of eevee stores the eight branches`() = runTest {
        routes.json("/v1/pokemon/133", "backend_detail_133.json")
        val repository = repository()
        assertEquals(success, repository.refreshDetail(133))
        assertEquals(8, repository.observeDetail(133).first().value().evolutionChain.evolvesTo.size)
    }

    @Test
    fun `refreshDetail twice replaces the previous detail`() = runTest {
        routes.json("/v1/pokemon/1", "backend_detail_1.json")
        val repository = repository()
        repository.refreshDetail(1)
        routes.respond(
            "/v1/pokemon/1", 200,
            PokemonJsonSamples.text("backend_detail_1.json").replace("\"heightDecimeters\":7", "\"heightDecimeters\":99"),
        )
        assertEquals(success, repository.refreshDetail(1))
        assertEquals(99, repository.observeDetail(1).first().value().heightDecimeters)
    }

    @Test
    fun `an unknown pokemon id is NotFound`() = runTest {
        routes.respond("/v1/pokemon/99999", 404, """{"error":{"code":"pokemon_not_found"}}""")
        val repository = repository()
        assertEquals(failure(DataError.NotFound), repository.refreshDetail(99999))
        assertNothingStored(repository)
    }

    @Test
    fun `upstream errors 502 and 503 are Http with the error code and store nothing`() = runTest {
        val repository = repository()
        routes.respond("/v1/pokemon/1", 502, """{"error":{"code":"upstream_unavailable","message":"x"}}""")
        assertEquals(failure(DataError.Network.Http(502, "upstream_unavailable")), repository.refreshDetail(1))
        routes.respond("/v1/pokemon/1", 503, """{"error":{"code":"not_ready"}}""")
        assertEquals(failure(DataError.Network.Http(503, "not_ready")), repository.refreshDetail(1))
        routes.respond("/v1/pokemon", 502, """{"error":{"code":"upstream_unavailable"}}""")
        assertEquals(failure(DataError.Network.Http(502, "upstream_unavailable")), repository.refreshPage(0, 20))
        routes.respond("/v1/pokemon/search", 503, """{"error":{"code":"not_ready"}}""")
        assertEquals(failure(DataError.Network.Http(503, "not_ready")), repository.refreshSearch("pikachu"))
        assertNothingStored(repository)
    }

    // ---- offline

    @Test
    fun `offline every refresh is NoConnection and the API is not called`() = runTest {
        monitor.online = false
        val repository = repository()
        val offline = failure(DataError.Network.NoConnection)

        assertEquals(offline, repository.refreshPage(0, 20))
        assertEquals(offline, repository.refreshSearch("pikachu"))
        assertEquals(offline, repository.refreshDetail(1))

        assertEquals(0, server.requestCount)
        assertNothingStored(repository)
    }

    @Test
    fun `coming back online refreshes normally`() = runTest {
        routes.json("/v1/pokemon", "backend_list.json")
        monitor.online = false
        val repository = repository()
        repository.refreshPage(0, 20)
        monitor.online = true
        assertEquals(success, repository.refreshPage(0, 20))
        assertEquals(1, server.requestCount)
    }

    // ---- error translation (layers.md §2)

    @Test
    fun `HTTP error body with a backend code gives Http with errorCode`() = runTest {
        val repository = repository()
        routes.respond("/v1/pokemon", 429, """{"error":{"code":"rate_limited","message":"Slow down","requestId":"r1"}}""")
        assertEquals(failure(DataError.Network.Http(429, "rate_limited")), repository.refreshPage(0, 20))
        routes.respond("/v1/pokemon", 500, "<html>oops</html>")
        assertEquals(failure(DataError.Network.Http(500)), repository.refreshPage(0, 20))
    }

    @Test
    fun `HTTP 404 is NotFound and 500 is Http`() = runTest {
        routes.respond("/v1/pokemon", 500)
        val repository = repository()
        assertEquals(failure(DataError.Network.Http(500)), repository.refreshPage(0, 20))
        routes.respond("/v1/pokemon", 404)
        assertEquals(failure(DataError.NotFound), repository.refreshPage(0, 20))
        assertNothingStored(repository)
    }

    @Test
    fun `a timeout is Timeout`() = runTest {
        interceptors = setOf(Interceptor { throw SocketTimeoutException("slow") })
        val repository = repository()
        assertEquals(failure(DataError.Network.Timeout), repository.refreshPage(0, 20))
        assertEquals(failure(DataError.Network.Timeout), repository.refreshSearch("pikachu"))
        assertEquals(failure(DataError.Network.Timeout), repository.refreshDetail(1))
        assertNothingStored(repository)
    }

    @Test
    fun `a refused connection is NoConnection`() = runTest {
        val repository = repository()
        server.close()
        assertEquals(failure(DataError.Network.NoConnection), repository.refreshPage(0, 20))
        assertNothingStored(repository)
    }

    @Test
    fun `broken json is a parse error and stores nothing`() = runTest {
        routes.respond("/v1/pokemon", 200, "{ not json")
        routes.respond("/v1/pokemon/search", 200, """{"items": "abc"}""")
        routes.respond("/v1/pokemon/1", 200, """{"id": "abc"}""")
        val repository = repository()

        val results = listOf(repository.refreshPage(0, 20), repository.refreshSearch("pikachu"), repository.refreshDetail(1))

        results.forEach { assertTrue("$it", it is DataResult.Failure && it.error is DataError.Network.Parse) }
        assertNothingStored(repository)
    }

    @Test
    fun `a write failure is Local Write`() = runTest {
        routes.json("/v1/pokemon", "backend_list.json")
        routes.json("/v1/pokemon/search", "backend_search_pikahcu.json")
        routes.json("/v1/pokemon/1", "backend_detail_1.json")
        val repository = repository()
        database.close()

        listOf(
            repository.refreshPage(0, 20),
            repository.refreshSearch("pikachu"),
            repository.refreshDetail(1),
        ).forEach { result ->
            assertTrue("Expected Local.Write but was $result", result is DataResult.Failure && result.error is DataError.Local.Write)
        }
    }

    // ---- local reads

    @Test
    fun `every observe function reports Local Read when the database fails`() = runTest {
        val repository = repository()
        database.close()
        listOf(
            repository.observeList(10).first(),
            repository.observeTotalCount().first(),
            repository.observeDetail(1).first(),
            repository.observeSearchLocal("1", 10).first(),
            repository.observeSearchLocal("bulbasaur", 10).first(),
            repository.observeSummaries(listOf(1, 2)).first(),
        ).forEach { result ->
            assertTrue("Expected Local.Read but was $result", result is DataResult.Failure && result.error is DataError.Local.Read)
        }
    }

    @Test
    fun `a blank local search is empty without reading storage`() = runTest {
        assertEquals(DataResult.Success(emptyList<PokemonSummary>()), repository().observeSearchLocal("  ", 10).first())
    }

    @Test
    fun `a detail row with broken json reports Local Read`() = runTest {
        val codec = PokemonJsonCodec()
        val good = PokemonFixtures.bulbasaurDetail.toEntity(codec, updatedAt = 0)
        database.pokemonDao().saveDetail(PokemonFixtures.bulbasaur.toEntity(), good.copy(typesJson = "not json"))

        val result = repository().observeDetail(1).first()

        assertTrue(result is DataResult.Failure && result.error is DataError.Local.Read)
    }

    @Test
    fun `detail is saved with the current time`() = runTest {
        routes.json("/v1/pokemon/1", "backend_detail_1.json")
        assertEquals(success, repository().refreshDetail(1))
        val updatedAt = database.openHelper.readableDatabase.query("SELECT updated_at FROM pokemon_detail").use { cursor ->
            cursor.moveToFirst()
            cursor.getLong(0)
        }
        assertTrue(updatedAt > 0)
    }
}
