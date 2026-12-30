package software.henrik.starwarsdemo.domain.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class StringNormalizerTest {
    @Test
    fun `unknown and n slash a normalize to null`() {
        assertNull(StringNormalizer.normalizeText("unknown"))
        assertNull(StringNormalizer.normalizeText("n/a"))
    }

    @Test
    fun `valid text is preserved and null stays null`() {
        assertEquals("Luke Skywalker", StringNormalizer.normalizeText("Luke Skywalker"))
        assertNull(StringNormalizer.normalizeText(null))
    }

    @Test
    fun `numeric text is parsed and invalid values become null`() {
        assertEquals(172, StringNormalizer.parseInt("172"))
        assertEquals(77.5, StringNormalizer.parseDouble("77.5"))
        assertNull(StringNormalizer.parseInt("unknown"))
        assertNull(StringNormalizer.parseDouble("not-a-number"))
        assertNull(StringNormalizer.parseLong(null))
    }
}