package software.henrik.starwarsdemo.presentation.list

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.Favorite
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import software.henrik.starwarsdemo.domain.repository.PageRepository

@OptIn(ExperimentalCoroutinesApi::class)
class PageListViewModelTest {
    @Test
    fun paginationCombinesPersistedPagesWithoutDuplicateItems() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val first = person(1, "Luke Skywalker")
            val second = person(2, "Leia Organa")
            val pages = FakePageRepository(
                mapOf(
                    1 to snapshot(1, listOf(first), hasNext = true),
                    2 to snapshot(2, listOf(first, second), hasNext = false),
                ),
            )
            val viewModel = PageListViewModel(
                pageRepository = pages,
                favoriteRepository = FakeFavoriteRepository(),
                connectivityMonitor = FakeConnectivityMonitor(ConnectivityState.Online),
            )

            viewModel.load(ResourceType.PEOPLE)
            advanceUntilIdle()
            viewModel.loadNextPage()
            advanceUntilIdle()

            val content = viewModel.state.value as ResourceListUiState.Content
            assertEquals(listOf(first.id, second.id), content.items.map { it.id })
            assertEquals(2, pages.requests.size)
            assertEquals(PageRequest(ResourceType.PEOPLE, 2, refresh = false), pages.requests.last())
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun offlineCacheIsStaleAndRefreshPreservesFavorite() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val person = person(1, "Luke Skywalker")
            val pageRepository = FakePageRepository(
                mapOf(1 to snapshot(1, listOf(person), hasNext = false, isStale = false)),
            )
            val favorite = Favorite(person.id, addedAt = 1L)
            val favoriteRepository = FakeFavoriteRepository(listOf(favorite))
            val offlineViewModel = PageListViewModel(
                pageRepository = pageRepository,
                favoriteRepository = favoriteRepository,
                connectivityMonitor = FakeConnectivityMonitor(ConnectivityState.Offline),
            )

            offlineViewModel.load(ResourceType.PEOPLE)
            advanceUntilIdle()

            val offlineContent = offlineViewModel.state.value as ResourceListUiState.Content
            assertTrue(offlineContent.isOffline)
            assertTrue(offlineContent.isStale)
            assertEquals(setOf(person.id), offlineContent.favoriteIds)

            val onlineViewModel = PageListViewModel(
                pageRepository = pageRepository,
                favoriteRepository = favoriteRepository,
                connectivityMonitor = FakeConnectivityMonitor(ConnectivityState.Online),
            )
            onlineViewModel.load(ResourceType.PEOPLE)
            advanceUntilIdle()
            onlineViewModel.refresh()
            advanceUntilIdle()

            val refreshedContent = onlineViewModel.state.value as ResourceListUiState.Content
            assertEquals(setOf(person.id), refreshedContent.favoriteIds)
            assertEquals(PageRequest(ResourceType.PEOPLE, 1, refresh = true), pageRepository.requests.last())
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun snapshot(
        page: Int,
        items: List<Person>,
        hasNext: Boolean,
        isStale: Boolean = true,
    ) = PageSnapshot(
        resourceType = ResourceType.PEOPLE,
        page = page,
        items = items,
        hasNext = hasNext,
        lastSyncedAt = 1_800_000_000_000L,
        isStale = isStale,
    )

    private fun person(id: Int, name: String) = Person(
        id = ResourceId(ResourceType.PEOPLE, id),
        name = name,
        heightCm = null,
        massKg = null,
        birthYear = null,
        gender = null,
        homeworldId = null,
        filmIds = emptyList(),
    )

    private data class PageRequest(val type: ResourceType, val page: Int, val refresh: Boolean)

    private class FakePageRepository(private val snapshots: Map<Int, PageSnapshot>) : PageRepository {
        val requests = mutableListOf<PageRequest>()

        override fun observePage(
            resourceType: ResourceType,
            page: Int,
            refresh: Boolean,
        ): Flow<AppResult<PageSnapshot>> {
            requests += PageRequest(resourceType, page, refresh)
            return flowOf(AppResult.Success(requireNotNull(snapshots[page])))
        }
    }

    private class FakeFavoriteRepository(favorites: List<Favorite> = emptyList()) : FavoriteRepository {
        private val observedFavorites = MutableStateFlow(favorites)

        override fun observeByType(type: ResourceType): Flow<List<Favorite>> = observedFavorites

        override suspend fun getById(id: ResourceId): Favorite? =
            observedFavorites.value.firstOrNull { it.id == id }

        override suspend fun upsert(favorite: Favorite) {
            observedFavorites.value = observedFavorites.value + favorite
        }

        override suspend fun delete(id: ResourceId) {
            observedFavorites.value = observedFavorites.value.filterNot { it.id == id }
        }
    }

    private class FakeConnectivityMonitor(initial: ConnectivityState) : ConnectivityMonitor {
        override val states = MutableStateFlow(initial)
    }
}