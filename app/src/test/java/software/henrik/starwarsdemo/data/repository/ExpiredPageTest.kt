package software.henrik.starwarsdemo.data.repository

import java.io.IOException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.ResourceType

class ExpiredPageTest {
    @org.junit.jupiter.api.Test
    fun `expired page cases run under Robolectric`() =
        assertRobolectricCases(RobolectricExpiredPageCases::class.java, expectedCount = 2)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricExpiredPageCases {
    @Test
    fun `expired offline cache remains available and stale`() = runBlocking {
        val rig = PageRepositoryRig(ConnectivityState.Offline)
        try {
            seedPerson(rig, fetchedAt = TEST_NOW_MILLIS - PAGE_TTL_MILLIS - 1)

            val result = rig.repository.observePage(ResourceType.PEOPLE).first() as AppResult.Success<PageSnapshot>

            assertTrue(result.value.isStale)
            assertEquals("Luke Skywalker", rig.database.peopleDao().observePage(1).first().single().name)
            assertEquals(1, rig.database.pageStateDao().get(ResourceType.PEOPLE, 1)?.page)
            assertTrue(rig.api.requests.isEmpty())
        } finally {
            rig.close()
        }
    }

    @Test
    fun `expired online cache is retained when the remote request fails`() = runBlocking {
        val rig = PageRepositoryRig()
        try {
            seedPerson(rig, fetchedAt = TEST_NOW_MILLIS - PAGE_TTL_MILLIS - 1)
            rig.api.peopleFailure = IOException("network unavailable")
            val cache = kotlinx.coroutines.CompletableDeferred<AppResult<PageSnapshot>>()
            val job = launch { rig.repository.observePage(ResourceType.PEOPLE).collect { cache.complete(it) } }

            val cached = withTimeout(1_000) { cache.await() } as AppResult.Success
            awaitPeopleCount(rig.api, 2)

            assertTrue(cached.value.isStale)
            assertEquals("Luke Skywalker", rig.database.peopleDao().observePage(1).first().single().name)
            assertEquals(1, rig.database.pageStateDao().get(ResourceType.PEOPLE, 1)?.page)
            assertEquals(2, rig.api.peopleCalls.get())
            job.cancelAndJoin()
        } finally {
            rig.close()
        }
    }
}