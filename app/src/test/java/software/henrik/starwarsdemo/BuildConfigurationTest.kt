package software.henrik.starwarsdemo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BuildConfigurationTest {
    @Test
    fun `application id matches the product package`() {
        assertEquals("software.henrik.starwarsdemo", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun `generated config uses the SWAPI primary and fallback`() {
        assertEquals("software.henrik.starwarsdemo", BuildConfig::class.java.packageName)
        assertTrue(BuildConfig.REMOTE_ENABLED)
        assertEquals(
            "https://swapi.dev/api/",
            BuildConfig::class.java.getField("API_PRIMARY_BASE_URL").get(null),
        )
        assertEquals(
            "https://swapi.info/api/",
            BuildConfig::class.java.getField("API_FALLBACK_BASE_URL").get(null),
        )
    }
}