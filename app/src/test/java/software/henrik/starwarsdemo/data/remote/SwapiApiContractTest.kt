package software.henrik.starwarsdemo.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import retrofit2.Retrofit
import software.henrik.starwarsdemo.data.remote.dto.SwapiPersonDto
import software.henrik.starwarsdemo.di.NetworkModule

class SwapiApiContractTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }
    @Test
    fun `all six endpoints use GET routes with trailing slash and list query parameters`() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            repeat(6) { server.enqueue(MockResponse().setBody("{}")) }
            val api = api(server)

            api.people(page = 2, search = "Luke")
            api.person(1)
            api.films(page = 3, search = "Hope")
            api.film(4)
            api.planets(page = 1, search = "Tatooine")
            api.planet(1)

            val requests = List(6) { server.takeRequest() }
            assertEquals(
                listOf(
                    "GET" to "/people/?page=2&search=Luke",
                    "GET" to "/people/1/",
                    "GET" to "/films/?page=3&search=Hope",
                    "GET" to "/films/4/",
                    "GET" to "/planets/?page=1&search=Tatooine",
                    "GET" to "/planets/1/",
                ),
                requests.map { it.method!! to it.path!! },
            )
        }
    }

    @Test
    fun `envelopes and resource DTOs accept unknown fields and nullable values`() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(
                MockResponse().setBody(
                    """{"count":1,"next":null,"previous":null,"extra":"ignored","results":[{"name":"Luke","height":null,"mass":null,"birth_year":null,"gender":null,"homeworld":null,"films":null,"extra":"ignored"}]}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"title":"A New Hope","episode_id":4,"opening_crawl":null,"director":"George Lucas","producer":null,"release_date":"1977-05-25","characters":null,"planets":null,"extra":"ignored"}""",
                ),
            )
            server.enqueue(
                MockResponse().setBody(
                    """{"name":"Tatooine","rotation_period":null,"orbital_period":"304","diameter":null,"climate":"arid","gravity":null,"terrain":"desert","surface_water":null,"population":null,"residents":null,"films":null,"extra":"ignored"}""",
                ),
            )
            val api = api(server)

            val people = api.people().results.single()
            val film = api.film(4)
            val planet = api.planet(1)

            assertEquals("Luke", people.name)
            assertNull(people.height)
            assertNull(people.homeworld)
            assertEquals(emptyList<String>(), people.films)
            assertEquals("A New Hope", film.title)
            assertNull(film.openingCrawl)
            assertEquals(emptyList<String>(), film.characters)
            assertEquals("Tatooine", planet.name)
            assertNull(planet.rotationPeriod)
            assertEquals(emptyList<String>(), planet.residents)
        }
    }

    @Test
    fun `explicit null result arrays are coerced to empty lists`() = runBlocking {
        MockWebServer().use { server ->
            server.start()
            server.enqueue(MockResponse().setBody("""{"results":null}"""))
            val api = api(server)

            assertEquals(emptyList<SwapiPersonDto>(), api.people().results)
        }
    }

    @Test
    fun `okhttp timeouts match the approved network contract`() {
        val client = NetworkModule.provideOkHttp()

        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(20_000, client.readTimeoutMillis)
    }

    private fun api(server: MockWebServer): SwapiApi = Retrofit.Builder()
        .baseUrl(server.url("/"))
        .client(OkHttpClient())
        .addConverterFactory(
            json.asConverterFactory("application/json".toMediaType()),
        )
        .build()
        .create(SwapiApi::class.java)
}