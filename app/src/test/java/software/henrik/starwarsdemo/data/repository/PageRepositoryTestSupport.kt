package software.henrik.starwarsdemo.data.repository

import androidx.room.Room
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.JUnitCore
import org.robolectric.RuntimeEnvironment
import software.henrik.starwarsdemo.data.local.db.AppDatabase
import software.henrik.starwarsdemo.data.local.db.FavoriteEntity
import software.henrik.starwarsdemo.data.local.db.PageStateEntity
import software.henrik.starwarsdemo.data.local.db.PersonEntity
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

internal const val PAGE_TTL_MILLIS = 24 * 60 * 60 * 1000L
internal const val TEST_NOW_MILLIS = 1_800_000_000_000L

internal fun assertRobolectricCases(testClass: Class<*>, expectedCount: Int) {
    val result = JUnitCore.runClasses(testClass)
    assertTrue(result.failures.joinToString("\n") { it.trace }, result.wasSuccessful())
    assertEquals(expectedCount, result.runCount)
}

internal class PageRepositoryRig(initialConnectivity: ConnectivityState = ConnectivityState.Online) {
    val database = Room.inMemoryDatabaseBuilder(
        RuntimeEnvironment.getApplication(),
        AppDatabase::class.java,
    ).allowMainThreadQueries().build()
    val api = FakeSwapiApi()
    val connectivity = FakeConnectivityMonitor(initialConnectivity)
    val clock = AdjustableClock(TEST_NOW_MILLIS)
    val repository = SwapiPageRepository(
        peopleDao = database.peopleDao(),
        filmsDao = database.filmsDao(),
        planetsDao = database.planetsDao(),
        pageStateDao = database.pageStateDao(),
        apiClient = SwapiApiClient(api, api),
        mapper = SwapiMapper(),
        connectivityMonitor = connectivity,
        clock = clock,
    )

    fun close() = database.close()
}

internal class FakeConnectivityMonitor(initialState: ConnectivityState) : ConnectivityMonitor {
    private val mutableStates = MutableStateFlow(initialState)
    override val states = mutableStates
}

internal class AdjustableClock(initialMillis: Long) : Clock() {
    var currentMillis = initialMillis

    override fun getZone(): ZoneId = ZoneId.of("UTC")

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = Instant.ofEpochMilli(currentMillis)
}

internal class FakeSwapiApi : SwapiApi {
    val requests = CopyOnWriteArrayList<String>()
    val peopleCalls = AtomicInteger()
    val peopleRequestStarted = CompletableDeferred<Unit>()
    var peopleGate: CompletableDeferred<Unit>? = null
    var peopleFailure: Throwable? = null
    var peopleResponse = SwapiEnvelope<SwapiPersonDto>()
    var filmsResponse = SwapiEnvelope<SwapiFilmDto>()
    var planetsResponse = SwapiEnvelope<SwapiPlanetDto>()

    override suspend fun people(page: Int?, search: String?): SwapiEnvelope<SwapiPersonDto> {
        requests += "people:$page"
        peopleCalls.incrementAndGet()
        peopleRequestStarted.complete(Unit)
        peopleGate?.await()
        peopleFailure?.let { throw it }
        return peopleResponse
    }

    override suspend fun person(id: Int): SwapiPersonDto = error("Detail endpoint is outside T-07")

    override suspend fun films(page: Int?, search: String?): SwapiEnvelope<SwapiFilmDto> {
        requests += "films:$page"
        return filmsResponse
    }

    override suspend fun film(id: Int): SwapiFilmDto = error("Detail endpoint is outside T-07")

    override suspend fun planets(page: Int?, search: String?): SwapiEnvelope<SwapiPlanetDto> {
        requests += "planets:$page"
        return planetsResponse
    }

    override suspend fun planet(id: Int): SwapiPlanetDto = error("Detail endpoint is outside T-07")
}

internal suspend fun seedPerson(
    rig: PageRepositoryRig,
    name: String = "Luke Skywalker",
    fetchedAt: Long = TEST_NOW_MILLIS,
    page: Int = 1,
) {
    rig.database.peopleDao().upsert(
        PersonEntity(
            localId = "people:1",
            remoteId = 1,
            name = name,
            heightCm = 172,
            massKg = 77.0,
            birthYear = "19BBY",
            gender = "male",
            homeworldId = 1,
            filmIds = emptyList(),
            page = page,
            fetchedAt = fetchedAt,
        ),
    )
    rig.database.pageStateDao().upsert(
        PageStateEntity(ResourceType.PEOPLE, page, fetchedAt, hasNext = true),
    )
}

internal suspend fun seedFavorite(rig: PageRepositoryRig) {
    rig.database.favoriteDao().upsert(
        FavoriteEntity(localId = "people:1", resourceType = ResourceType.PEOPLE, addedAt = TEST_NOW_MILLIS - 10),
    )
}

internal fun peopleResponse(name: String = "Luke Skywalker", count: Int = 1, next: String? = null) =
    SwapiEnvelope(
        count = count,
        next = next,
        results = (1..count).map { id ->
            SwapiPersonDto(
                name = if (id == 1) name else "Person $id",
                height = "172",
                mass = "77",
                birthYear = "19BBY",
                gender = "male",
                url = "https://swapi.dev/api/people/$id/",
            )
        },
    )

internal fun filmResponse(count: Int, next: String?) = SwapiEnvelope(
    count = count,
    next = next,
    results = (1..count).map { id ->
        SwapiFilmDto(
            title = "Film $id",
            episodeId = id,
            url = "https://swapi.dev/api/films/$id/",
        )
    },
)

internal fun planetResponse(count: Int, next: String?) = SwapiEnvelope(
    count = count,
    next = next,
    results = (1..count).map { id ->
        SwapiPlanetDto(
            name = "Planet $id",
            url = "https://swapi.dev/api/planets/$id/",
        )
    },
)

internal suspend fun awaitPeopleCount(api: FakeSwapiApi, count: Int) {
    while (api.peopleCalls.get() < count) delay(1)
}