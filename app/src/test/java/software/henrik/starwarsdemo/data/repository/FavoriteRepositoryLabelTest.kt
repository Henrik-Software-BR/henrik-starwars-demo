package software.henrik.starwarsdemo.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.data.local.db.FavoriteDao
import software.henrik.starwarsdemo.data.local.db.FilmEntity
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PersonEntity
import software.henrik.starwarsdemo.data.local.db.PlanetEntity
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType

class FavoriteRepositoryLabelTest {
    @Test
    fun `favorite labels are resolved from the matching local resource dao`() = runTest {
        val peopleDao = mockk<PeopleDao>()
        val filmsDao = mockk<FilmsDao>()
        val planetsDao = mockk<PlanetsDao>()
        val repository = FavoriteRepositoryImpl(mockk<FavoriteDao>(), peopleDao, filmsDao, planetsDao)
        coEvery { peopleDao.getById("people:1") } returns person("people:1", "Luke Skywalker")
        coEvery { filmsDao.getById("films:1") } returns film("films:1", "A New Hope")
        coEvery { planetsDao.getById("planets:1") } returns planet("planets:1", "Tatooine")

        assertEquals("Luke Skywalker", repository.getLocalLabel(ResourceId(ResourceType.PEOPLE, 1)))
        assertEquals("A New Hope", repository.getLocalLabel(ResourceId(ResourceType.FILMS, 1)))
        assertEquals("Tatooine", repository.getLocalLabel(ResourceId(ResourceType.PLANETS, 1)))

        coVerify(exactly = 1) { peopleDao.getById("people:1") }
        coVerify(exactly = 1) { filmsDao.getById("films:1") }
        coVerify(exactly = 1) { planetsDao.getById("planets:1") }
    }

    @Test
    fun `missing local resource has no label to display`() = runTest {
        val peopleDao = mockk<PeopleDao>()
        val repository = FavoriteRepositoryImpl(
            favoriteDao = mockk<FavoriteDao>(),
            peopleDao = peopleDao,
            filmsDao = mockk<FilmsDao>(),
            planetsDao = mockk<PlanetsDao>(),
        )
        coEvery { peopleDao.getById("people:404") } returns null

        assertNull(repository.getLocalLabel(ResourceId(ResourceType.PEOPLE, 404)))
        coVerify(exactly = 1) { peopleDao.getById("people:404") }
    }

    private fun person(localId: String, name: String) = PersonEntity(
        localId = localId,
        remoteId = localId.substringAfterLast(':').toInt(),
        name = name,
        heightCm = null,
        massKg = null,
        birthYear = null,
        gender = null,
        homeworldId = null,
        filmIds = emptyList(),
        page = null,
        fetchedAt = 0L,
    )

    private fun film(localId: String, title: String) = FilmEntity(
        localId = localId,
        remoteId = localId.substringAfterLast(':').toInt(),
        title = title,
        episodeId = 4,
        openingCrawl = null,
        director = null,
        producer = null,
        releaseDate = null,
        characterIds = emptyList(),
        planetIds = emptyList(),
        page = null,
        fetchedAt = 0L,
    )

    private fun planet(localId: String, name: String) = PlanetEntity(
        localId = localId,
        remoteId = localId.substringAfterLast(':').toInt(),
        name = name,
        rotationPeriodHours = null,
        orbitalPeriodDays = null,
        diameterKm = null,
        climate = null,
        gravity = null,
        terrain = null,
        surfaceWaterPercent = null,
        population = null,
        residentIds = emptyList(),
        filmIds = emptyList(),
        page = null,
        fetchedAt = 0L,
    )
}