package software.henrik.starwarsdemo.domain

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchMatch
import software.henrik.starwarsdemo.domain.model.SearchResults
import software.henrik.starwarsdemo.domain.model.SwapiResource
import software.henrik.starwarsdemo.domain.repository.SearchRepository
import software.henrik.starwarsdemo.domain.usecase.GlobalSearchUseCase

class GlobalSearchUseCaseTest {
    @Test
    fun `normalizes query searches all categories serially and uses persisted remote matches`() = runTest {
        val repository = RecordingSearchRepository()
        val remoteMatches = ResourceType.entries.associateWith { listOf(person(it, 1)) }
        repository.remoteResults = remoteMatches.mapValues { AppResult.Success(it.value) }
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online))

        val result = useCase("  LuKe   Skywalker  ") as AppResult.Success

        assertEquals("luke skywalker", result.value.query)
        assertEquals(ConnectivityState.Online, result.value.connectivity)
        assertEquals(ResourceType.entries.toList(), repository.remoteCalls.map { it.first })
        assertEquals(listOf("luke skywalker"), repository.remoteCalls.map { it.second }.distinct())
        assertEquals(1, repository.maxConcurrentRemoteCalls)
        assertTrue(repository.localCalls.isEmpty())
        ResourceType.entries.forEach { type ->
            assertEquals(remoteMatches.getValue(type), result.value.categories.getValue(type).matches.map { it.resource })
            assertTrue(result.value.categories.getValue(type).matches.none(SearchMatch::isStale))
            assertNull(result.value.categories.getValue(type).failure)
        }
    }

    @Test
    fun `partial remote failure uses only that category local matches as stale`() = runTest {
        val repository = RecordingSearchRepository()
        val remotePeople = person(ResourceType.PEOPLE, 1)
        val remotePlanets = person(ResourceType.PLANETS, 3)
        val localMatches = ResourceType.entries.associateWith { type ->
            listOf(SearchMatch(person(type, 10 + type.ordinal), isStale = false))
        }
        repository.localResult = AppResult.Success(SearchResults(localMatches))
        repository.remoteResults = mapOf(
            ResourceType.PEOPLE to AppResult.Success(listOf(remotePeople)),
            ResourceType.FILMS to AppResult.Failure(AppError.Network(retryable = true)),
            ResourceType.PLANETS to AppResult.Success(listOf(remotePlanets)),
        )
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online))

        val result = useCase("Luke") as AppResult.Success

        assertEquals("luke", result.value.query)
        assertEquals(listOf("luke" to true), repository.localCalls)
        assertEquals(listOf(remotePeople), result.value.categories.getValue(ResourceType.PEOPLE).matches.map { it.resource })
        assertEquals(listOf(remotePlanets), result.value.categories.getValue(ResourceType.PLANETS).matches.map { it.resource })
        val failedCategory = result.value.categories.getValue(ResourceType.FILMS)
        assertEquals(localMatches.getValue(ResourceType.FILMS).map { it.resource }, failedCategory.matches.map { it.resource })
        assertTrue(failedCategory.matches.all(SearchMatch::isStale))
        assertTrue(failedCategory.failure is AppError.Network)
        assertFalse(result.value.categories.getValue(ResourceType.PEOPLE).matches.single().isStale)
        assertNull(result.value.categories.getValue(ResourceType.PEOPLE).failure)
    }

    @Test
    fun `total remote failure preserves all local matches stale and marks every category failed`() = runTest {
        val repository = RecordingSearchRepository()
        val localMatches = ResourceType.entries.associateWith { type ->
            listOf(SearchMatch(person(type, 20 + type.ordinal), isStale = false))
        }
        repository.localResult = AppResult.Success(SearchResults(localMatches))
        repository.remoteResults = ResourceType.entries.associateWith {
            AppResult.Failure(AppError.Network(retryable = true))
        }
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online))

        val result = useCase("Leia") as AppResult.Success

        assertEquals(ResourceType.entries.toSet(), result.value.categories.keys)
        result.value.categories.forEach { (type, category) ->
            assertEquals(localMatches.getValue(type).map { it.resource }, category.matches.map { it.resource })
            assertTrue(category.matches.all(SearchMatch::isStale))
            assertTrue(category.failure is AppError.Network)
        }
    }

    @Test
    fun `total remote failure without local matches returns retryable failure`() = runTest {
        val repository = RecordingSearchRepository().apply {
            remoteResults = ResourceType.entries.associateWith {
                AppResult.Failure(AppError.Network(retryable = true))
            }
        }
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online))

        val result = useCase("Leia")

        assertTrue(result is AppResult.Failure)
        assertTrue((result as AppResult.Failure).error is AppError.Network)
        assertEquals(ResourceType.entries.toList(), repository.remoteCalls.map { it.first })
    }

    @Test
    fun `offline search returns all local categories stale without remote calls`() = runTest {
        val repository = RecordingSearchRepository()
        val localMatches = ResourceType.entries.associateWith { type ->
            listOf(SearchMatch(person(type, 30 + type.ordinal), isStale = false))
        }
        repository.localResult = AppResult.Success(SearchResults(localMatches))
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Offline))

        val result = useCase("  Luke ") as AppResult.Success

        assertEquals(ConnectivityState.Offline, result.value.connectivity)
        assertEquals(listOf("luke" to true), repository.localCalls)
        assertTrue(repository.remoteCalls.isEmpty())
        result.value.categories.values.forEach { category ->
            assertTrue(category.matches.all(SearchMatch::isStale))
            assertNull(category.failure)
        }
    }

    @Test
    fun `unknown connectivity never sends remote requests`() = runTest {
        val repository = RecordingSearchRepository()
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Unknown))

        val result = useCase("Luke") as AppResult.Success

        assertEquals(ConnectivityState.Unknown, result.value.connectivity)
        assertTrue(repository.remoteCalls.isEmpty())
        assertEquals(listOf("luke" to true), repository.localCalls)
    }

    @Test
    fun `successful empty categories represent a genuine no match result`() = runTest {
        val repository = RecordingSearchRepository()
        val useCase = GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online))

        val result = useCase("Nobody") as AppResult.Success

        assertTrue(result.value.isEmpty)
        assertTrue(result.value.categories.values.all { it.failure == null && it.matches.isEmpty() })
        assertTrue(repository.localCalls.isEmpty())
    }

    private fun person(type: ResourceType, id: Int): SwapiResource = Person(
        id = ResourceId(type, id),
        name = "Resource ${type.path} $id",
        heightCm = null,
        massKg = null,
        birthYear = null,
        gender = null,
        homeworldId = null,
        filmIds = emptyList(),
    )

    private class FakeConnectivityMonitor(initial: ConnectivityState) : ConnectivityMonitor {
        override val states = MutableStateFlow(initial)
    }

    private class RecordingSearchRepository : SearchRepository {
        var localResult: AppResult<SearchResults> = AppResult.Success(
            SearchResults(ResourceType.entries.associateWith { emptyList() }),
        )
        var remoteResults: Map<ResourceType, AppResult<List<SwapiResource>>> = emptyMap()
        val localCalls = mutableListOf<Pair<String, Boolean>>()
        val remoteCalls = mutableListOf<Pair<ResourceType, String>>()
        var maxConcurrentRemoteCalls = 0
            private set
        private var activeRemoteCalls = 0

        override suspend fun searchLocal(query: String, forceStale: Boolean): AppResult<SearchResults> {
            localCalls += query to forceStale
            return if (forceStale && localResult is AppResult.Success) {
                val value = (localResult as AppResult.Success).value
                AppResult.Success(
                    SearchResults(
                        value.matches.mapValues { (_, matches) -> matches.map { it.copy(isStale = true) } },
                    ),
                )
            } else {
                localResult
            }
        }

        override suspend fun searchRemote(
            resourceType: ResourceType,
            query: String,
        ): AppResult<List<SwapiResource>> {
            activeRemoteCalls++
            maxConcurrentRemoteCalls = maxOf(maxConcurrentRemoteCalls, activeRemoteCalls)
            remoteCalls += resourceType to query
            return try {
                delay(1)
                remoteResults[resourceType] ?: AppResult.Success(emptyList())
            } finally {
                activeRemoteCalls--
            }
        }
    }
}