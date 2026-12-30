package software.henrik.starwarsdemo.data.local.db

import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

class SearchLocalDaoTest {
    @org.junit.jupiter.api.Test
    fun `Room local search cases run under Robolectric`() {
        val result = JUnitCore.runClasses(RobolectricSearchLocalDaoCases::class.java)

        assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
        assertEquals(3, result.runCount)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricSearchLocalDaoCases {
    private val database: AppDatabase by lazy {
        Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @Test
    fun `people local search matches page-backed and search-only records`() = runBlocking {
        database.peopleDao().upsertAll(
            listOf(
                person(localId = "people:1", name = "Luke Skywalker", page = 1),
                person(localId = "people:2", name = "Luke Skywalker II", page = null),
                person(localId = "people:3", name = "Leia Organa", page = 2),
            ),
        )

        val matches = database.peopleDao().searchLocal("lUkE")

        assertEquals(listOf("people:1", "people:2"), matches.map(PersonEntity::localId).sorted())
    }

    @Test
    fun `films local search matches partial title without page restriction`() = runBlocking {
        database.filmsDao().upsertAll(
            listOf(
                film(localId = "films:1", title = "A New Hope", page = 1),
                film(localId = "films:2", title = "The Empire Strikes Back", page = null),
            ),
        )

        val matches = database.filmsDao().searchLocal("empire")

        assertEquals(listOf("films:2"), matches.map(FilmEntity::localId))
    }

    @Test
    fun `planets local search is case insensitive across canonical records`() = runBlocking {
        database.planetsDao().upsertAll(
            listOf(
                planet(localId = "planets:1", name = "Tatooine", page = 1),
                planet(localId = "planets:2", name = "Tatooine Outpost", page = null),
                planet(localId = "planets:3", name = "Alderaan", page = 1),
            ),
        )

        val matches = database.planetsDao().searchLocal("tAtOo")

        assertEquals(listOf("planets:1", "planets:2"), matches.map(PlanetEntity::localId).sorted())
    }

    private fun person(localId: String, name: String, page: Int?) = PersonEntity(
        localId = localId,
        remoteId = localId.substringAfter(':').toInt(),
        name = name,
        heightCm = null,
        massKg = null,
        birthYear = null,
        gender = null,
        homeworldId = null,
        filmIds = emptyList(),
        page = page,
        fetchedAt = 1_800_000_000_000L,
    )

    private fun film(localId: String, title: String, page: Int?) = FilmEntity(
        localId = localId,
        remoteId = localId.substringAfter(':').toInt(),
        title = title,
        episodeId = 1,
        openingCrawl = null,
        director = null,
        producer = null,
        releaseDate = null,
        characterIds = emptyList(),
        planetIds = emptyList(),
        page = page,
        fetchedAt = 1_800_000_000_000L,
    )

    private fun planet(localId: String, name: String, page: Int?) = PlanetEntity(
        localId = localId,
        remoteId = localId.substringAfter(':').toInt(),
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
        page = page,
        fetchedAt = 1_800_000_000_000L,
    )
}