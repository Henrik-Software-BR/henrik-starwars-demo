package software.henrik.starwarsdemo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.presentation.list.AVATAR_COLOR_COUNT
import software.henrik.starwarsdemo.presentation.list.avatarPresentation

class ResourceAvatarPresentationTest {
    @Test
    fun `avatar uses initials and stable color derived from the name`() {
        val first = avatarPresentation("Luke Skywalker")
        val second = avatarPresentation("Luke Skywalker")

        assertEquals("LS", first.initials)
        assertEquals(first.colorIndex, second.colorIndex)
        assertTrue(first.colorIndex in 0 until AVATAR_COLOR_COUNT)
    }

    @Test
    fun `empty name has a safe placeholder initial`() {
        assertEquals("?", avatarPresentation(null).initials)
        assertEquals("?", avatarPresentation(" ").initials)
    }

    @Test
    fun `droid initials ignore punctuation`() {
        assertEquals("C3", avatarPresentation("C-3PO").initials)
    }
}