package software.henrik.starwarsdemo.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceType

class OfflinePageTest {
    @org.junit.jupiter.api.Test
    fun `offline page cases run under Robolectric`() =
        assertRobolectricCases(RobolectricOfflinePageCases::class.java, expectedCount = 2)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricOfflinePageCases {
    @Test
    fun `offline cache is returned stale and no request is sent`() = runBlocking {
        val rig = PageRepositoryRig(ConnectivityState.Offline)
        try {
            seedPerson(rig)

            val result = rig.repository.observePage(ResourceType.PEOPLE).first() as AppResult.Success<PageSnapshot>

            assertTrue(result.value.isStale)
            assertEquals("Luke Skywalker", (result.value.items.single() as Person).name)
            assertTrue(rig.api.requests.isEmpty())
        } finally {
            rig.close()
        }
    }

    @Test
    fun `offline or unknown without cache returns retryable failure without a request`() = runBlocking {
        listOf(ConnectivityState.Offline, ConnectivityState.Unknown).forEach { state ->
            val rig = PageRepositoryRig(state)
            try {
                val result = rig.repository.observePage(ResourceType.PEOPLE).first()

                assertEquals(AppResult.Failure(AppError.Network(retryable = true)), result)
                assertTrue(rig.api.requests.isEmpty())
            } finally {
                rig.close()
            }
        }
    }
}