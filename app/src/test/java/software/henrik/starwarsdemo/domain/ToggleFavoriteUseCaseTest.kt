package software.henrik.starwarsdemo.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import software.henrik.starwarsdemo.domain.model.Favorite
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import software.henrik.starwarsdemo.domain.usecase.ToggleFavoriteUseCase

class ToggleFavoriteUseCaseTest {
    @Test
    fun `toggle adds then removes only a local favorite`() = runBlocking {
        val repository = InMemoryFavoriteRepository()
        val useCase = ToggleFavoriteUseCase(
            repository,
            Clock.fixed(Instant.ofEpochMilli(123L), ZoneOffset.UTC),
        )
        val id = ResourceId(ResourceType.PEOPLE, 1)

        useCase(id)

        assertEquals(Favorite(id, addedAt = 123L), repository.getById(id))

        useCase(id)

        assertNull(repository.getById(id))
        assertEquals(listOf(id, id), repository.localOperations)
    }
}

private class InMemoryFavoriteRepository : FavoriteRepository {
    private val favorites = mutableMapOf<ResourceId, Favorite>()
    val localOperations = mutableListOf<ResourceId>()

    override fun observeByType(type: ResourceType): Flow<List<Favorite>> = flowOf(
        favorites.values.filter { it.id.type == type }.sortedByDescending(Favorite::addedAt),
    )

    override suspend fun getById(id: ResourceId): Favorite? = favorites[id]

    override suspend fun upsert(favorite: Favorite) {
        localOperations += favorite.id
        favorites[favorite.id] = favorite
    }

    override suspend fun delete(id: ResourceId) {
        localOperations += id
        favorites.remove(id)
    }
}