package software.henrik.starwarsdemo.presentation.search

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchResults
import software.henrik.starwarsdemo.domain.model.SwapiResource
import software.henrik.starwarsdemo.domain.repository.SearchRepository
import software.henrik.starwarsdemo.domain.usecase.GlobalSearchUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @Test
    fun `debounces 350 milliseconds then searches all categories and restores list below minimum`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = RecordingSearchRepository()
            val viewModel = SearchViewModel(
                GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online)),
            )

            viewModel.state.test {
                assertEquals(SearchViewModelState.Idle, awaitItem())
                viewModel.onQueryChanged("  LUKE  ")
                runCurrent()
                assertEquals(SearchViewModelState.Searching("  LUKE  "), awaitItem())
                advanceTimeBy(349)
                runCurrent()
                assertTrue(repository.remoteCalls.isEmpty())

                advanceTimeBy(1)
                runCurrent()
                val results = awaitItem() as SearchViewModelState.Results
                assertEquals("luke", results.results.query)
                assertEquals(ResourceType.entries.toList(), repository.remoteCalls.map { it.first })
                assertEquals(listOf("luke"), repository.remoteCalls.map { it.second }.distinct())
                assertEquals(1, repository.maxConcurrentRemoteCalls)

                viewModel.onQueryChanged("lu")
                runCurrent()
                assertEquals(SearchViewModelState.Idle, awaitItem())
                viewModel.onQueryChanged("")
                runCurrent()
                assertEquals(SearchViewModelState.Idle, viewModel.state.value)
                assertEquals(ResourceType.entries.size, repository.remoteCalls.size)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `new query cancels the in flight search and only publishes the latest result`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = RecordingSearchRepository(blockQuery = "luke")
            val viewModel = SearchViewModel(
                GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online)),
            )

            viewModel.state.test {
                assertEquals(SearchViewModelState.Idle, awaitItem())
                viewModel.onQueryChanged("Luke")
                runCurrent()
                assertEquals(SearchViewModelState.Searching("Luke"), awaitItem())
                advanceTimeBy(350)
                runCurrent()
                assertEquals(ResourceType.PEOPLE to "luke", repository.startedRemoteCalls.receive())

                viewModel.onQueryChanged("Leia")
                runCurrent()
                assertEquals(SearchViewModelState.Searching("Leia"), awaitItem())
                assertTrue(repository.cancelledQueries.contains("luke"))
                advanceTimeBy(350)
                runCurrent()

                val latest = awaitItem() as SearchViewModelState.Results
                assertEquals("leia", latest.results.query)
                assertTrue(repository.remoteCalls.all { it.second == "leia" || it.second == "luke" })
                assertFalse(repository.remoteCalls.any { it.second == "luke" && it.first != ResourceType.PEOPLE })
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `total failure without cache exposes retry and retry starts a fresh search`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = RecordingSearchRepository().apply { failRemote = true }
            val viewModel = SearchViewModel(
                GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online)),
            )

            viewModel.state.test {
                assertEquals(SearchViewModelState.Idle, awaitItem())
                viewModel.onQueryChanged("Luke")
                runCurrent()
                assertEquals(SearchViewModelState.Searching("Luke"), awaitItem())
                advanceTimeBy(350)
                runCurrent()
                val failure = awaitItem() as SearchViewModelState.Error
                assertEquals("luke", failure.query)
                assertTrue(failure.error is AppError.Network)

                repository.failRemote = false
                viewModel.retry()
                runCurrent()
                assertEquals(SearchViewModelState.Searching("luke"), awaitItem())
                val retried = awaitItem() as SearchViewModelState.Results
                assertEquals("luke", retried.results.query)
                assertEquals(ResourceType.entries.size * 2, repository.remoteCalls.size)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `empty one and two character terms make no requests and restore the normal list`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = RecordingSearchRepository()
            val viewModel = SearchViewModel(
                GlobalSearchUseCase(repository, FakeConnectivityMonitor(ConnectivityState.Online)),
            )

            viewModel.onQueryChanged("Luke")
            runCurrent()
            advanceTimeBy(100)
            runCurrent()
            viewModel.onQueryChanged("ab")
            runCurrent()
            assertEquals(SearchViewModelState.Idle, viewModel.state.value)
            viewModel.onQueryChanged("a")
            runCurrent()
            viewModel.onQueryChanged("")
            runCurrent()
            advanceTimeBy(500)
            runCurrent()

            assertTrue(repository.remoteCalls.isEmpty())
            assertTrue(repository.localCalls.isEmpty())
            assertEquals(SearchViewModelState.Idle, viewModel.state.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeConnectivityMonitor(initial: ConnectivityState) : ConnectivityMonitor {
        override val states = MutableStateFlow(initial)
    }

    private class RecordingSearchRepository(
        private val blockQuery: String? = null,
    ) : SearchRepository {
        var failRemote = false
        val localCalls = mutableListOf<Pair<String, Boolean>>()
        val remoteCalls = mutableListOf<Pair<ResourceType, String>>()
        val startedRemoteCalls = Channel<Pair<ResourceType, String>>(Channel.UNLIMITED)
        val cancelledQueries = mutableListOf<String>()
        var maxConcurrentRemoteCalls = 0
            private set
        private var activeRemoteCalls = 0
        private val blockedCall = CompletableDeferred<Unit>()

        override suspend fun searchLocal(query: String, forceStale: Boolean): AppResult<SearchResults> {
            localCalls += query to forceStale
            return AppResult.Success(SearchResults(ResourceType.entries.associateWith { emptyList() }))
        }

        override suspend fun searchRemote(
            resourceType: ResourceType,
            query: String,
        ): AppResult<List<SwapiResource>> {
            activeRemoteCalls++
            maxConcurrentRemoteCalls = maxOf(maxConcurrentRemoteCalls, activeRemoteCalls)
            remoteCalls += resourceType to query
            startedRemoteCalls.send(resourceType to query)
            return try {
                if (query == blockQuery) {
                    try {
                        blockedCall.await()
                    } catch (cancellation: kotlinx.coroutines.CancellationException) {
                        cancelledQueries += query
                        throw cancellation
                    }
                }
                if (failRemote) {
                    AppResult.Failure(AppError.Network(retryable = true))
                } else {
                    AppResult.Success(listOf(person(resourceType)))
                }
            } finally {
                activeRemoteCalls--
            }
        }
    }

    private companion object {
        fun person(type: ResourceType): SwapiResource = Person(
            id = ResourceId(type, 1),
            name = "Resource ${type.path}",
            heightCm = null,
            massKg = null,
            birthYear = null,
            gender = null,
            homeworldId = null,
            filmIds = emptyList(),
        )
    }
}