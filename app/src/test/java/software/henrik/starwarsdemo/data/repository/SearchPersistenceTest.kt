package software.henrik.starwarsdemo.data.repository

import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.JUnitCore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.local.db.AppDatabase
import software.henrik.starwarsdemo.data.local.db.FilmEntity
import software.henrik.starwarsdemo.data.local.db.PageStateEntity
import software.henrik.starwarsdemo.data.local.db.PersonEntity
import software.henrik.starwarsdemo.data.local.db.PlanetEntity
import software.henrik.starwarsdemo.data.mapper.SwapiMapper
import software.henrik.starwarsdemo.data.remote.SwapiApi
import software.henrik.starwarsdemo.data.remote.SwapiApiClient
import software.henrik.starwarsdemo.data.remote.dto.SwapiEnvelope
import software.henrik.starwarsdemo.data.remote.dto.SwapiFilmDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPersonDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPlanetDto
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.SearchRepository
import software.henrik.starwarsdemo.domain.usecase.SearchLocalUseCase

class SearchPersistenceTest {
    @org.junit.jupiter.api.Test
    fun `search persistence cases run under Robolectric`() {
        assertRobolectricCases(RobolectricSearchPersistenceCases::class.java, expectedCount = 3)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricSearchPersistenceCases {
    private lateinit var database: AppDatabase
    private lateinit var api: RecordingSearchApi
    private lateinit var repository: SearchRepository
    private lateinit var clock: AdjustableClock

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        api = RecordingSearchApi()
        clock = AdjustableClock(TEST_NOW_MILLIS)
        repository = SwapiSearchRepository(
            peopleDao = database.peopleDao(),
            filmsDao = database.filmsDao(),
            planetsDao = database.planetsDao(),
            apiClient = SwapiApiClient(api, api),
            mapper = SwapiMapper(),
            connectivityMonitor = FakeConnectivityMonitor(ConnectivityState.Online),
            clock = clock,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `remote search persists all resources and preserves page state freshness`() = runBlocking {
        seedPageBackedEntities()
        api.peopleResponse = SwapiEnvelope(
            results = listOf(
                SwapiPersonDto(name = "Updated Luke", url = "https://swapi.dev/api/people/1/"),
                SwapiPersonDto(name = "Leia Organa", url = "https://swapi.dev/api/people/2/"),
            ),
        )
        api.filmsResponse = SwapiEnvelope(
            results = listOf(
                SwapiFilmDto(title = "Updated Hope", url = "https://swapi.dev/api/films/1/"),
                SwapiFilmDto(title = "Empire Strikes Back", url = "https://swapi.dev/api/films/2/"),
            ),
        )
        api.planetsResponse = SwapiEnvelope(
            results = listOf(
                SwapiPlanetDto(name = "Updated Tatooine", url = "https://swapi.dev/api/planets/1/"),
                SwapiPlanetDto(name = "Alderaan", url = "https://swapi.dev/api/planets/2/"),
            ),
        )

        val people = repository.searchRemote(ResourceType.PEOPLE, "search term").successValue()
        val films = repository.searchRemote(ResourceType.FILMS, "search term").successValue()
        val planets = repository.searchRemote(ResourceType.PLANETS, "search term").successValue()

        assertEquals(listOf("Updated Luke", "Leia Organa"), people.map { it.displayName })
        assertEquals(listOf("Updated Hope", "Empire Strikes Back"), films.map { it.displayName })
        assertEquals(listOf("Updated Tatooine", "Alderaan"), planets.map { it.displayName })
        assertEquals(2, database.peopleDao().getById("people:1")?.page)
        assertEquals(3, database.filmsDao().getById("films:1")?.page)
        assertEquals(4, database.planetsDao().getById("planets:1")?.page)
        assertEquals(TEST_NOW_MILLIS, database.peopleDao().getById("people:1")?.fetchedAt)
        assertEquals(TEST_NOW_MILLIS, database.filmsDao().getById("films:1")?.fetchedAt)
        assertEquals(TEST_NOW_MILLIS, database.planetsDao().getById("planets:1")?.fetchedAt)
        assertNull(database.peopleDao().getById("people:2")?.page)
        assertNull(database.filmsDao().getById("films:2")?.page)
        assertNull(database.planetsDao().getById("planets:2")?.page)
        assertEquals(
            PageStateEntity(ResourceType.PEOPLE, 2, 150L, hasNext = true),
            database.pageStateDao().get(ResourceType.PEOPLE, 2),
        )
        assertEquals(
            PageStateEntity(ResourceType.FILMS, 3, 250L, hasNext = false),
            database.pageStateDao().get(ResourceType.FILMS, 3),
        )
        assertEquals(
            PageStateEntity(ResourceType.PLANETS, 4, 350L, hasNext = true),
            database.pageStateDao().get(ResourceType.PLANETS, 4),
        )
        assertNull(database.pageStateDao().get(ResourceType.PEOPLE, 1))
        assertNull(database.pageStateDao().get(ResourceType.FILMS, 1))
        assertNull(database.pageStateDao().get(ResourceType.PLANETS, 1))
        assertEquals(listOf("people:search term", "films:search term", "planets:search term"), api.requests)
    }

    @Test
    fun `offline local search groups all resource hits without requests and marks expired data stale`() = runBlocking {
        database.peopleDao().upsert(
            person("people:1", "Droid R2-D2", page = null, fetchedAt = TEST_NOW_MILLIS - PAGE_TTL_MILLIS),
        )
        database.filmsDao().upsert(film("films:1", "Droid Uprising", page = 1, fetchedAt = TEST_NOW_MILLIS))
        database.planetsDao().upsert(planet("planets:1", "Droid Factory", page = null, fetchedAt = TEST_NOW_MILLIS))
        repository = repository.withConnectivity(ConnectivityState.Offline)

        val results = SearchLocalUseCase(repository)("droid").successValue()

        assertEquals(1, results.matches[ResourceType.PEOPLE]?.size)
        assertEquals(1, results.matches[ResourceType.FILMS]?.size)
        assertEquals(1, results.matches[ResourceType.PLANETS]?.size)
        assertTrue(results.matches.getValue(ResourceType.PEOPLE).single().isStale)
        assertTrue(results.matches.getValue(ResourceType.FILMS).single().isStale)
        assertTrue(results.matches.getValue(ResourceType.PLANETS).single().isStale)
        assertEquals(1, database.peopleDao().searchLocal("droid").size)
        assertEquals(1, database.filmsDao().searchLocal("droid").size)
        assertEquals(1, database.planetsDao().searchLocal("droid").size)
        assertTrue(repository.searchRemote(ResourceType.PEOPLE, "droid") is AppResult.Failure)
        assertTrue(api.requests.isEmpty())
    }

    @Test
    fun `local search classifies records at the TTL boundary without expunging them`() = runBlocking {
        database.peopleDao().upsertAll(
            listOf(
                person(
                    "people:8",
                    "Old Search Hit",
                    page = null,
                    fetchedAt = TEST_NOW_MILLIS - PAGE_TTL_MILLIS,
                ),
                person(
                    "people:9",
                    "Fresh Search Hit",
                    page = null,
                    fetchedAt = TEST_NOW_MILLIS - PAGE_TTL_MILLIS + 1,
                ),
            ),
        )

        val results = SearchLocalUseCase(repository)("search hit").successValue()

        assertTrue(
            results.matches.getValue(ResourceType.PEOPLE).single { it.resource.id.remoteId == 8 }.isStale,
        )
        assertFalse(
            results.matches.getValue(ResourceType.PEOPLE).single { it.resource.id.remoteId == 9 }.isStale,
        )
        assertEquals("Old Search Hit", database.peopleDao().getById("people:8")?.name)
        assertEquals("Fresh Search Hit", database.peopleDao().getById("people:9")?.name)
        assertTrue(api.requests.isEmpty())
    }

    private suspend fun seedPageBackedEntities() {
        database.peopleDao().upsert(person("people:1", "Luke", page = 2, fetchedAt = 100L))
        database.filmsDao().upsert(film("films:1", "Hope", page = 3, fetchedAt = 200L))
        database.planetsDao().upsert(planet("planets:1", "Tatooine", page = 4, fetchedAt = 300L))
        database.pageStateDao().upsert(PageStateEntity(ResourceType.PEOPLE, 2, 150L, hasNext = true))
        database.pageStateDao().upsert(PageStateEntity(ResourceType.FILMS, 3, 250L, hasNext = false))
        database.pageStateDao().upsert(PageStateEntity(ResourceType.PLANETS, 4, 350L, hasNext = true))
    }

    private fun person(localId: String, name: String, page: Int?, fetchedAt: Long) = PersonEntity(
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
        fetchedAt = fetchedAt,
    )

    private fun film(localId: String, title: String, page: Int?, fetchedAt: Long) = FilmEntity(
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
        fetchedAt = fetchedAt,
    )

    private fun planet(localId: String, name: String, page: Int?, fetchedAt: Long) = PlanetEntity(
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
        fetchedAt = fetchedAt,
    )

    private fun SearchRepository.withConnectivity(state: ConnectivityState): SearchRepository =
        SwapiSearchRepository(
            peopleDao = database.peopleDao(),
            filmsDao = database.filmsDao(),
            planetsDao = database.planetsDao(),
            apiClient = SwapiApiClient(api, api),
            mapper = SwapiMapper(),
            connectivityMonitor = FakeConnectivityMonitor(state),
            clock = clock,
        )
}

private class RecordingSearchApi : SwapiApi {
    val requests = mutableListOf<String>()
    var peopleResponse = SwapiEnvelope<SwapiPersonDto>()
    var filmsResponse = SwapiEnvelope<SwapiFilmDto>()
    var planetsResponse = SwapiEnvelope<SwapiPlanetDto>()

    override suspend fun people(page: Int?, search: String?): SwapiEnvelope<SwapiPersonDto> {
        requests += "people:$search"
        return peopleResponse
    }

    override suspend fun person(id: Int): SwapiPersonDto = error("Detail endpoint is outside T-10")

    override suspend fun films(page: Int?, search: String?): SwapiEnvelope<SwapiFilmDto> {
        requests += "films:$search"
        return filmsResponse
    }

    override suspend fun film(id: Int): SwapiFilmDto = error("Detail endpoint is outside T-10")

    override suspend fun planets(page: Int?, search: String?): SwapiEnvelope<SwapiPlanetDto> {
        requests += "planets:$search"
        return planetsResponse
    }

    override suspend fun planet(id: Int): SwapiPlanetDto = error("Detail endpoint is outside T-10")
}

private fun <T> AppResult<T>.successValue(): T = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> throw AssertionError("Expected success, got $error")
}