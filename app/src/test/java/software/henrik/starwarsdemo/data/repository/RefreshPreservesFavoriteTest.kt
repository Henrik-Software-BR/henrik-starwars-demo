package software.henrik.starwarsdemo.data.repository

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.domain.model.ResourceType

class RefreshPreservesFavoriteTest {
    @org.junit.jupiter.api.Test
    fun `refresh preserves favorite integration case runs under Robolectric`() =
        assertRobolectricCases(RobolectricRefreshPreservesFavoriteCases::class.java, expectedCount = 1)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricRefreshPreservesFavoriteCases {
    @Test
    fun `explicit refresh bypasses ttl and leaves favorite untouched`() = runBlocking {
        val rig = PageRepositoryRig()
        try {
            seedPerson(rig)
            seedFavorite(rig)
            rig.api.peopleResponse = peopleResponse(name = "Updated Luke", count = 1, next = null)
            val job = launch {
                rig.repository.observePage(ResourceType.PEOPLE, refresh = true).collect()
            }

            rig.api.peopleRequestStarted.await()
            withTimeout(2_000) {
                rig.database.peopleDao().observePage(1).first { it.singleOrNull()?.name == "Updated Luke" }
            }

            assertEquals(listOf("people:1"), rig.api.requests)
            assertFalse(rig.database.pageStateDao().get(ResourceType.PEOPLE, 1)!!.hasNext)
            assertEquals(TEST_NOW_MILLIS, rig.database.pageStateDao().get(ResourceType.PEOPLE, 1)!!.fetchedAt)
            assertNotNull(rig.database.favoriteDao().observeByType(ResourceType.PEOPLE).first().singleOrNull())
            job.cancelAndJoin()
        } finally {
            rig.close()
        }
    }
}