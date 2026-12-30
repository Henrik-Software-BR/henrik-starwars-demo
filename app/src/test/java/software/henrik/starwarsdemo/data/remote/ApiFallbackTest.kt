package software.henrik.starwarsdemo.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class ApiFallbackTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }
    @Test
    fun `a primary 5xx retries the same request on fallback`() = runBlocking {
        withServers { primary, fallback ->
            primary.enqueue(MockResponse().setResponseCode(503))
            fallback.enqueue(MockResponse().setBody(peopleEnvelope()))
            val client = client(primary, fallback)

            val result = client.people()

            assertInstanceOf(AppResult.Success::class.java, result)
            assertEquals("/people/", primary.takeRequest().path)
            assertEquals("/people/", fallback.takeRequest().path)
        }
    }

    @Test
    fun `each new request starts at primary after a successful fallback`() = runBlocking {
        withServers { primary, fallback ->
            primary.enqueue(MockResponse().setResponseCode(503))
            primary.enqueue(MockResponse().setBody(peopleEnvelope()))
            fallback.enqueue(MockResponse().setBody(peopleEnvelope()))
            val client = client(primary, fallback)

            assertInstanceOf(AppResult.Success::class.java, client.people())
            assertInstanceOf(AppResult.Success::class.java, client.people())

            assertEquals(2, primary.requestCount)
            assertEquals(1, fallback.requestCount)
        }
    }

    @Test
    fun `a 4xx response is typed and does not trigger fallback`() = runBlocking {
        withServers { primary, fallback ->
            primary.enqueue(MockResponse().setResponseCode(404))
            val client = client(primary, fallback)

            val result = client.people()

            assertEquals(AppResult.Failure(AppError.HttpError(404)), result)
            assertEquals(0, fallback.requestCount)
        }
    }

    @Test
    fun `connection failure retries on fallback`() = runBlocking {
        val primary = MockWebServer()
        val fallback = MockWebServer()
        primary.start()
        fallback.start()
        val primaryApi = api(primary)
        primary.shutdown()
        fallback.enqueue(MockResponse().setBody(peopleEnvelope()))

        try {
            val result = SwapiApiClient(primaryApi, api(fallback)).people()

            assertInstanceOf(AppResult.Success::class.java, result)
            assertEquals(1, fallback.requestCount)
        } finally {
            fallback.shutdown()
        }
    }

    @Test
    fun `read timeout retries on fallback`() = runBlocking {
        withServers { primary, fallback ->
            primary.enqueue(
                MockResponse()
                    .setBody(peopleEnvelope())
                    .setBodyDelay(300, TimeUnit.MILLISECONDS),
            )
            fallback.enqueue(MockResponse().setBody(peopleEnvelope()))
            val timeoutClient = OkHttpClient.Builder()
                .connectTimeout(1, TimeUnit.SECONDS)
                .readTimeout(100, TimeUnit.MILLISECONDS)
                .build()
            val client = client(primary, fallback, timeoutClient)

            val result = client.people()

            assertInstanceOf(AppResult.Success::class.java, result)
            assertEquals(1, fallback.requestCount)
        }
    }

    @Test
    fun `malformed json returns a typed serialization error without fallback`() = runBlocking {
        withServers { primary, fallback ->
            primary.enqueue(MockResponse().setBody("{not-json"))
            val client = client(primary, fallback)

            val result = client.people()

            assertInstanceOf(AppResult.Failure::class.java, result)
            assertInstanceOf(AppError.SerializationError::class.java, (result as AppResult.Failure).error)
            assertEquals(0, fallback.requestCount)
        }
    }

    @Test
    fun `calls through one client never overlap`() = runBlocking {
        withServers { primary, fallback ->
            val active = AtomicInteger()
            val maximumActive = AtomicInteger()
            primary.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val nowActive = active.incrementAndGet()
                    maximumActive.updateAndGet { current -> maxOf(current, nowActive) }
                    Thread.sleep(100)
                    active.decrementAndGet()
                    return MockResponse().setBody(peopleEnvelope())
                }
            }
            val client = client(primary, fallback)

            val results = listOf(
                async(Dispatchers.IO) { client.people() },
                async(Dispatchers.IO) { client.people() },
            ).awaitAll()

            assertTrue(results.all { it is AppResult.Success })
            assertEquals(1, maximumActive.get())
        }
    }

    private fun client(
        primary: MockWebServer,
        fallback: MockWebServer,
        httpClient: OkHttpClient = OkHttpClient(),
    ) = SwapiApiClient(api(primary, httpClient), api(fallback, httpClient))

    private fun api(server: MockWebServer, client: OkHttpClient = OkHttpClient()): SwapiApi =
        retrofit2.Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType()),
            )
            .build()
            .create(SwapiApi::class.java)

    private fun peopleEnvelope() =
        """{"count":0,"next":null,"previous":null,"results":[]}"""

    private suspend fun withServers(block: suspend (MockWebServer, MockWebServer) -> Unit) {
        MockWebServer().use { primary ->
            primary.start()
            MockWebServer().use { fallback ->
                fallback.start()
                block(primary, fallback)
            }
        }
    }
}