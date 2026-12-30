package software.henrik.starwarsdemo.data.repository

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.local.db.PageStateEntity
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceType

class FirstPageCacheTest {
    @org.junit.jupiter.api.Test
    fun `page repository integration cases run under Robolectric`() =
        assertRobolectricCases(RobolectricFirstPageCacheCases::class.java, expectedCount = 3)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricFirstPageCacheCases {
    @Test
    fun `first page fetches ten records and persists page state for all resources`() = runBlocking {
        val rig = PageRepositoryRig()
        try {
            rig.api.peopleResponse = peopleResponse(count = 10, next = "https://swapi.dev/api/people/?page=2")
            rig.api.filmsResponse = filmResponse(count = 10, next = "https://swapi.dev/api/films/?page=2")
            rig.api.planetsResponse = planetResponse(count = 10, next = "https://swapi.dev/api/planets/?page=2")

            val pages = ResourceType.entries.associateWith { resource ->
                val result = rig.repository.observePage(resource, page = 1).first { it is AppResult.Success }
                (result as AppResult.Success<PageSnapshot>).value
            }

            assertEquals(10, pages.values.first().items.size)
            assertTrue(pages.values.all { it.items.size == 10 && it.hasNext && !it.isStale })
            assertEquals(listOf("people:1", "films:1", "planets:1"), rig.api.requests)
            assertEquals(10, rig.database.peopleDao().observePage(1).first().size)
            assertEquals(10, rig.database.filmsDao().observePage(1).first().size)
            assertEquals(10, rig.database.planetsDao().observePage(1).first().size)
            ResourceType.entries.forEach { resource ->
                assertEquals(PageStateEntity(resource, 1, TEST_NOW_MILLIS, hasNext = true), rig.database.pageStateDao().get(resource, 1))
            }
        } finally {
            rig.close()
        }
    }

    @Test
    fun `cached page is emitted before a pending network refresh completes`() = runBlocking {
        val rig = PageRepositoryRig()
        try {
            seedPerson(rig, fetchedAt = TEST_NOW_MILLIS - PAGE_TTL_MILLIS - 1)
            rig.api.peopleGate = kotlinx.coroutines.CompletableDeferred()
            val firstResult = kotlinx.coroutines.CompletableDeferred<AppResult<PageSnapshot>>()
            val job = launch { rig.repository.observePage(ResourceType.PEOPLE).collect { firstResult.complete(it) } }

            rig.api.peopleRequestStarted.await()
            val cached = withTimeout(1_000) { firstResult.await() } as AppResult.Success<PageSnapshot>
            assertEquals("Luke Skywalker", (cached.value.items.single() as Person).name)
            assertTrue(cached.value.isStale)
            assertFalse(job.isCompleted)
            job.cancelAndJoin()
        } finally {
            rig.close()
        }
    }

    @Test
    fun `fresh online cache avoids a remote request`() = runBlocking {
        val rig = PageRepositoryRig()
        try {
            seedPerson(rig)
            val job = launch { rig.repository.observePage(ResourceType.PEOPLE).collect() }
            kotlinx.coroutines.delay(50)

            assertTrue(rig.api.requests.isEmpty())
            assertEquals("Luke Skywalker", rig.database.peopleDao().observePage(1).first().single().name)
            job.cancelAndJoin()
        } finally {
            rig.close()
        }
    }
}