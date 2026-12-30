package software.henrik.starwarsdemo

import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JUnit5DiscoveryTest {
    @Test
    fun `JUnit 5 discovers tests with the configured application identity`() {
        assertEquals("software.henrik.starwarsdemo", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun `MockWebServer test dependency starts locally`() {
        MockWebServer().use { server ->
            server.start()
            assertTrue(server.port > 0)
        }
    }
}