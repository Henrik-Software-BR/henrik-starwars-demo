package software.henrik.starwarsdemo.domain

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.domain.model.Film
import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.DetailRelationRepository
import software.henrik.starwarsdemo.domain.usecase.ResolveRelatedEntities

class ResolveRelatedEntitiesTest {
    @Test
    fun `resolves each related id in order and returns typed availability`() = runBlocking {
        val firstId = ResourceId(ResourceType.PLANETS, 1)
        val secondId = ResourceId(ResourceType.FILMS, 2)
        val repository = RecordingDetailRelationRepository(
            mapOf(
                firstId to RelatedEntity.Unavailable(firstId),
                secondId to RelatedEntity.Available(testFilm(secondId)),
            ),
        )

        val result = ResolveRelatedEntities(repository)(listOf(firstId, secondId))

        assertEquals(listOf(firstId, secondId), repository.requestedIds)
        assertEquals(
            listOf(
                RelatedEntity.Unavailable(firstId),
                RelatedEntity.Available(testFilm(secondId)),
            ),
            result,
        )
    }
}

private class RecordingDetailRelationRepository(
    private val results: Map<ResourceId, RelatedEntity>,
) : DetailRelationRepository {
    val requestedIds = mutableListOf<ResourceId>()

    override suspend fun resolve(id: ResourceId): RelatedEntity {
        requestedIds += id
        return results.getValue(id)
    }
}

private fun testFilm(id: ResourceId) = Film(
    id = id,
    title = "Film",
    episodeId = 1,
    openingCrawl = null,
    director = null,
    producer = null,
    releaseDate = null,
    characterIds = emptyList(),
    planetIds = emptyList(),
)