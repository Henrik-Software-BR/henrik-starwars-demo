package software.henrik.starwarsdemo.data.repository

import androidx.room.Room
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.local.db.AppDatabase
import software.henrik.starwarsdemo.data.local.db.FavoriteEntity
import software.henrik.starwarsdemo.data.local.db.FilmEntity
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
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.PlanetDetail
import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.usecase.ObserveFilmDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePersonDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePlanetDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ResolveRelatedEntities

class DetailRelationRepositoryTest {
    @org.junit.jupiter.api.Test
    fun `detail relation repository cases run under Robolectric`() =
        assertRobolectricCases(RobolectricDetailRelationCases::class.java, expectedCount = 8)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RobolectricDetailRelationCases {
    @Test
    fun `cached relation is used without a request`() = runBlocking {
        val rig = DetailRepositoryRig(ConnectivityState.Online)
        try {
            rig.database.peopleDao().upsert(personEntity(filmIds = listOf(2)))
            rig.database.filmsDao().upsert(filmEntity(id = 2, title = "Cached film", page = 1))

            val detail = rig.observePerson(1).resolvedPersonDetail()

            assertEquals("Cached film", (detail.films.single() as RelatedEntity.Available).resource.displayName)
            assertTrue(rig.api.requests.isEmpty())
        } finally {
            rig.close()
        }
    }

    @Test
    fun `missing relations offline or unknown are unavailable without a request`() = runBlocking {
        listOf(ConnectivityState.Offline, ConnectivityState.Unknown).forEach { state ->
            val rig = DetailRepositoryRig(state)
            try {
                rig.database.peopleDao().upsert(personEntity(filmIds = listOf(2)))

                val detail = rig.observePerson(1).resolvedPersonDetail()

                assertEquals(RelatedEntity.Unavailable(ResourceId(ResourceType.FILMS, 2)), detail.films.single())
                assertTrue(rig.api.requests.isEmpty())
            } finally {
                rig.close()
            }
        }
    }

    @Test
    fun `remote relation is persisted before its name is emitted and preserves page and favorite`() = runBlocking {
        val rig = DetailRepositoryRig(ConnectivityState.Online)
        try {
            rig.database.peopleDao().upsert(personEntity(filmIds = listOf(2, 3)))
            rig.database.filmsDao().upsert(filmEntity(id = 2, title = "Cached title", page = 4))
            rig.database.favoriteDao().upsert(
                FavoriteEntity("films:3", ResourceType.FILMS, addedAt = 123L),
            )
            rig.api.filmResponse = SwapiFilmDto(title = "Remote title", episodeId = 2)
            rig.api.beforeFilmResponse = { id ->
                rig.database.filmsDao().upsert(filmEntity(id, title = "Concurrent title", page = 4))
            }

            val detail = rig.observePerson(1).resolvedPersonDetail()
            val cachedRelation = (detail.films[0] as RelatedEntity.Available).resource
            val remoteRelation = (detail.films[1] as RelatedEntity.Available).resource
            val cached = rig.database.filmsDao().getById("films:3")

            assertEquals("Cached title", cachedRelation.displayName)
            assertEquals("Remote title", remoteRelation.displayName)
            assertNotNull(cached)
            assertEquals("Remote title", cached?.title)
            assertEquals(4, cached?.page)
            assertEquals(123L, rig.database.favoriteDao().observeByType(ResourceType.FILMS).first().single().addedAt)
            assertEquals(listOf("film:3"), rig.api.requests)
        } finally {
            rig.close()
        }
    }

    @Test
    fun `relation failure keeps cached primary detail available`() = runBlocking {
        val rig = DetailRepositoryRig(ConnectivityState.Online)
        try {
            rig.database.peopleDao().upsert(personEntity(filmIds = listOf(2)))
            rig.api.filmFailure = IOException("unavailable")

            val detail = rig.observePerson(1).resolvedPersonDetail()

            assertEquals("Luke", detail.person.name)
            assertEquals(RelatedEntity.Unavailable(ResourceId(ResourceType.FILMS, 2)), detail.films.single())
        } finally {
            rig.close()
        }
    }

    @Test
    fun `film detail resolves cached characters and planets`() = runBlocking {
        val rig = DetailRepositoryRig(ConnectivityState.Offline)
        try {
            rig.database.filmsDao().upsert(
                filmEntity(id = 3, title = "A New Hope", page = null).copy(characterIds = listOf(1), planetIds = listOf(4)),
            )
            rig.database.peopleDao().upsert(personEntity())

            val detail = rig.observeFilm(3).resolvedFilmDetail()

            assertEquals("Luke", ((detail.characters.single() as RelatedEntity.Available).resource).displayName)
            assertEquals(RelatedEntity.Unavailable(ResourceId(ResourceType.PLANETS, 4)), detail.planets.single())
            assertTrue(rig.api.requests.isEmpty())
        } finally {
            rig.close()
        }
    }

    @Test
    fun `planet detail resolves cached residents and films`() = runBlocking {
        val rig = DetailRepositoryRig(ConnectivityState.Offline)
        try {
            rig.database.planetsDao().upsert(planetEntity(id = 4, residentIds = listOf(1), filmIds = listOf(5)))
            rig.database.peopleDao().upsert(personEntity())
            rig.database.filmsDao().upsert(filmEntity(id = 5, title = "Cached film", page = null))

            val detail = rig.observePlanet(4).resolvedPlanetDetail()

            assertEquals("Luke", ((detail.residents.single() as RelatedEntity.Available).resource).displayName)
            assertEquals("Cached film", ((detail.films.single() as RelatedEntity.Available).resource).displayName)
            assertTrue(rig.api.requests.isEmpty())
        } finally {
            rig.close()
        }
    }

    @Test
    fun `missing primary detail is fetched online and persisted before it is emitted`() = runBlocking {
        val rig = DetailRepositoryRig(ConnectivityState.Online)
        try {
            rig.api.personResponse = SwapiPersonDto(name = "Fetched Luke")

            val detail = rig.observePerson(7).resolvedPersonDetail()
            val cached = rig.database.peopleDao().getById("people:7")

            assertEquals("Fetched Luke", detail.person.name)
            assertEquals("Fetched Luke", cached?.name)
            assertEquals(listOf("person:7"), rig.api.requests)
        } finally {
            rig.close()
        }
    }

    @Test
    fun `missing primary detail offline or unknown fails without a request`() = runBlocking {
        listOf(ConnectivityState.Offline, ConnectivityState.Unknown).forEach { state ->
            val rig = DetailRepositoryRig(state)
            try {
                val result = rig.observePerson(7).first()

                assertTrue(result is AppResult.Failure)
                assertTrue(rig.api.requests.isEmpty())
            } finally {
                rig.close()
            }
        }
    }
}

private class DetailRepositoryRig(initialConnectivity: ConnectivityState) {
    val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(),
        AppDatabase::class.java,
    ).allowMainThreadQueries().build()
    val api = DetailFakeSwapiApi()
    private val connectivity = TestConnectivityMonitor(initialConnectivity)
    private val mapper = SwapiMapper()
    private val apiClient = SwapiApiClient(api, api)
    private val relationRepository = SwapiDetailRelationRepository(
        peopleDao = database.peopleDao(),
        filmsDao = database.filmsDao(),
        planetsDao = database.planetsDao(),
        apiClient = apiClient,
        mapper = mapper,
        connectivityMonitor = connectivity,
        clock = TestClock(),
    )
    private val detailRepository = SwapiDetailRepository(
        peopleDao = database.peopleDao(),
        filmsDao = database.filmsDao(),
        planetsDao = database.planetsDao(),
        apiClient = apiClient,
        mapper = mapper,
        connectivityMonitor = connectivity,
        resolveRelatedEntities = ResolveRelatedEntities(relationRepository),
        clock = TestClock(),
    )

    fun observePerson(id: Int) = ObservePersonDetailUseCase(detailRepository)(id)

    fun observeFilm(id: Int) = ObserveFilmDetailUseCase(detailRepository)(id)

    fun observePlanet(id: Int) = ObservePlanetDetailUseCase(detailRepository)(id)

    fun close() = database.close()
}

private suspend fun Flow<AppResult<PersonDetail>>.resolvedPersonDetail(): PersonDetail =
    (first { result ->
        result is AppResult.Success &&
            result.value.homeworld !is RelatedEntity.Resolving &&
            result.value.films.none { it is RelatedEntity.Resolving }
    } as AppResult.Success<PersonDetail>).value

private suspend fun Flow<AppResult<FilmDetail>>.resolvedFilmDetail(): FilmDetail =
    (first { result ->
        result is AppResult.Success &&
            result.value.characters.none { it is RelatedEntity.Resolving } &&
            result.value.planets.none { it is RelatedEntity.Resolving }
    } as AppResult.Success<FilmDetail>).value

private suspend fun Flow<AppResult<PlanetDetail>>.resolvedPlanetDetail(): PlanetDetail =
    (first { result ->
        result is AppResult.Success &&
            result.value.residents.none { it is RelatedEntity.Resolving } &&
            result.value.films.none { it is RelatedEntity.Resolving }
    } as AppResult.Success<PlanetDetail>).value

private class TestConnectivityMonitor(state: ConnectivityState) : ConnectivityMonitor {
    override val states = kotlinx.coroutines.flow.MutableStateFlow(state)
}

private class TestClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.of("UTC")

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = Instant.ofEpochMilli(1_800_000_000_000L)
}

private class DetailFakeSwapiApi : SwapiApi {
    val requests = CopyOnWriteArrayList<String>()
    var personFailure: Throwable? = null
    var filmFailure: Throwable? = null
    var planetFailure: Throwable? = null
    var beforeFilmResponse: suspend (Int) -> Unit = {}
    var personResponse = SwapiPersonDto(name = "Remote person")
    var filmResponse = SwapiFilmDto(title = "Remote film", episodeId = 1)
    var planetResponse = SwapiPlanetDto(name = "Remote planet")

    override suspend fun people(page: Int?, search: String?) = SwapiEnvelope<SwapiPersonDto>()

    override suspend fun person(id: Int): SwapiPersonDto {
        requests += "person:$id"
        personFailure?.let { throw it }
        return personResponse.copy(url = "https://swapi.dev/api/people/$id/")
    }

    override suspend fun films(page: Int?, search: String?) = SwapiEnvelope<SwapiFilmDto>()

    override suspend fun film(id: Int): SwapiFilmDto {
        requests += "film:$id"
        filmFailure?.let { throw it }
        beforeFilmResponse(id)
        return filmResponse.copy(url = "https://swapi.dev/api/films/$id/")
    }

    override suspend fun planets(page: Int?, search: String?) = SwapiEnvelope<SwapiPlanetDto>()

    override suspend fun planet(id: Int): SwapiPlanetDto {
        requests += "planet:$id"
        planetFailure?.let { throw it }
        return planetResponse.copy(url = "https://swapi.dev/api/planets/$id/")
    }
}

private fun personEntity(filmIds: List<Int> = emptyList()) = PersonEntity(
    localId = "people:1",
    remoteId = 1,
    name = "Luke",
    heightCm = 172,
    massKg = 77.0,
    birthYear = "19BBY",
    gender = "male",
    homeworldId = null,
    filmIds = filmIds,
    page = 1,
    fetchedAt = 1_800_000_000_000L,
)

private fun planetEntity(id: Int, residentIds: List<Int>, filmIds: List<Int>) = PlanetEntity(
    localId = "planets:$id",
    remoteId = id,
    name = "Planet $id",
    rotationPeriodHours = null,
    orbitalPeriodDays = null,
    diameterKm = null,
    climate = null,
    gravity = null,
    terrain = null,
    surfaceWaterPercent = null,
    population = null,
    residentIds = residentIds,
    filmIds = filmIds,
    page = null,
    fetchedAt = 1_800_000_000_000L,
)

private fun filmEntity(id: Int, title: String, page: Int?) = FilmEntity(
    localId = "films:$id",
    remoteId = id,
    title = title,
    episodeId = id,
    openingCrawl = null,
    director = null,
    producer = null,
    releaseDate = null,
    characterIds = emptyList(),
    planetIds = emptyList(),
    page = page,
    fetchedAt = 1_800_000_000_000L,
)