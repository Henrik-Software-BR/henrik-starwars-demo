package software.henrik.starwarsdemo.domain.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UrlIdParserTest {
    @Test
    fun `parses final numeric segment with or without trailing slash`() {
        assertEquals(1, UrlIdParser.parse("https://swapi.dev/api/people/1/"))
        assertEquals(42, UrlIdParser.parse("https://swapi.dev/api/planets/42"))
    }

    @Test
    fun `invalid and missing identifiers return null`() {
        assertNull(UrlIdParser.parse(null))
        assertNull(UrlIdParser.parse("https://swapi.dev/api/people/unknown/"))
        assertNull(UrlIdParser.parse("not a url"))
    }
}