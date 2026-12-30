package software.henrik.starwarsdemo.presentation.favorite

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import software.henrik.starwarsdemo.domain.model.Favorite
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import software.henrik.starwarsdemo.domain.usecase.ObserveFavoritesUseCase
import software.henrik.starwarsdemo.domain.usecase.ResolveFavoriteLabelsUseCase
import software.henrik.starwarsdemo.domain.usecase.ToggleFavoriteUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class FavoriteViewModelTest {
    @Test
    fun `pending toggle ignores same id while allowing a different id`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        try {
            val repository = BlockingFavoriteRepository()
            val viewModel = FavoriteViewModel(
                ObserveFavoritesUseCase(repository),
                ToggleFavoriteUseCase(repository, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                ResolveFavoriteLabelsUseCase(repository),
            )
            val firstId = ResourceId(ResourceType.PEOPLE, 1)
            val secondId = ResourceId(ResourceType.FILMS, 1)

            viewModel.state.test {
                val initial = awaitItem() as FavoriteViewModelState.Content
                assertEquals(ResourceType.entries.toSet(), initial.groups.keys)

                viewModel.toggle(firstId)
                assertEquals(firstId, repository.addRequests.receive())
                val firstPending = awaitItem() as FavoriteViewModelState.Content
                assertEquals(setOf(firstId), firstPending.pendingIds)

                viewModel.toggle(firstId)
                viewModel.toggle(secondId)
                assertEquals(secondId, repository.addRequests.receive())
                val bothPending = awaitItem() as FavoriteViewModelState.Content
                assertEquals(setOf(firstId, secondId), bothPending.pendingIds)

                repository.complete(firstId)
                var onePending = awaitItem() as FavoriteViewModelState.Content
                while (onePending.pendingIds != setOf(secondId)) {
                    onePending = awaitItem() as FavoriteViewModelState.Content
                }
                assertEquals(setOf(secondId), onePending.pendingIds)

                repository.complete(secondId)
                var completed = awaitItem() as FavoriteViewModelState.Content
                while (
                    completed.pendingIds.isNotEmpty() ||
                    completed.groups.getValue(ResourceType.PEOPLE) != listOf(firstId) ||
                    completed.groups.getValue(ResourceType.FILMS) != listOf(secondId)
                ) {
                    completed = awaitItem() as FavoriteViewModelState.Content
                }
                assertTrue(completed.pendingIds.isEmpty())
                assertEquals(listOf(firstId), completed.groups.getValue(ResourceType.PEOPLE))
                assertEquals(listOf(secondId), completed.groups.getValue(ResourceType.FILMS))
                assertEquals("Local ${firstId.localId}", completed.labels[firstId])
                assertEquals("Local ${secondId.localId}", completed.labels[secondId])
                cancelAndIgnoreRemainingEvents()
            }

            val recreatedViewModel = FavoriteViewModel(
                ObserveFavoritesUseCase(repository),
                ToggleFavoriteUseCase(repository, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                ResolveFavoriteLabelsUseCase(repository),
            )
            recreatedViewModel.state.test {
                val restored = awaitItem() as FavoriteViewModelState.Content
                assertEquals(listOf(firstId), restored.groups.getValue(ResourceType.PEOPLE))
                assertEquals(listOf(secondId), restored.groups.getValue(ResourceType.FILMS))
                assertEquals("Local ${firstId.localId}", restored.labels[firstId])
                assertEquals("Local ${secondId.localId}", restored.labels[secondId])
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}

private class BlockingFavoriteRepository : FavoriteRepository {
    private val favorites = ResourceType.entries.associateWith { MutableStateFlow<List<Favorite>>(emptyList()) }
    val addRequests = Channel<ResourceId>(Channel.UNLIMITED)
    private val completions = mutableMapOf<ResourceId, CompletableDeferred<Unit>>()

    override fun observeByType(type: ResourceType): Flow<List<Favorite>> = favorites.getValue(type).asStateFlow()

    override suspend fun getById(id: ResourceId): Favorite? =
        favorites.getValue(id.type).value.firstOrNull { it.id == id }

    override suspend fun getLocalLabel(id: ResourceId): String = "Local ${id.localId}"

    override suspend fun upsert(favorite: Favorite) {
        val completion = CompletableDeferred<Unit>()
        completions[favorite.id] = completion
        addRequests.send(favorite.id)
        completion.await()
        favorites.getValue(favorite.id.type).value =
            favorites.getValue(favorite.id.type).value + favorite
    }

    override suspend fun delete(id: ResourceId) {
        favorites.getValue(id.type).value = favorites.getValue(id.type).value.filterNot { it.id == id }
    }

    fun complete(id: ResourceId) {
        completions.getValue(id).complete(Unit)
    }
}