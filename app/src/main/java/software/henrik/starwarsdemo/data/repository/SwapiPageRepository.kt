package software.henrik.starwarsdemo.data.repository

import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PageStateDao
import software.henrik.starwarsdemo.data.local.db.PageStateEntity
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import software.henrik.starwarsdemo.data.mapper.SwapiMapper
import software.henrik.starwarsdemo.data.remote.SwapiApiClient
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.PageSnapshot
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SwapiResource
import software.henrik.starwarsdemo.domain.repository.PageRepository
import software.henrik.starwarsdemo.domain.util.UrlIdParser

@Singleton
class SwapiPageRepository @Inject constructor(
    private val peopleDao: PeopleDao,
    private val filmsDao: FilmsDao,
    private val planetsDao: PlanetsDao,
    private val pageStateDao: PageStateDao,
    private val apiClient: SwapiApiClient,
    private val mapper: SwapiMapper,
    private val connectivityMonitor: ConnectivityMonitor,
    private val clock: Clock,
) : PageRepository {
    override fun observePage(
        resourceType: ResourceType,
        page: Int,
        refresh: Boolean,
    ): Flow<AppResult<PageSnapshot>> = channelFlow {
        require(page >= PageRepository.FIRST_PAGE)

        val connectivity = connectivityMonitor.states.first()
        val cachedPage = readSnapshot(resourceType, page, connectivity)
        val hasCache = cachedPage != null
        if (cachedPage != null) {
            send(AppResult.Success(cachedPage))
        }

        if (connectivity != ConnectivityState.Online) {
            if (!hasCache) {
                send(AppResult.Failure(AppError.Network(retryable = true)))
                return@channelFlow
            }
            observeSnapshots(resourceType, page, connectivity, forceStale = true).collect { snapshot ->
                send(AppResult.Success(snapshot))
            }
            return@channelFlow
        }

        val shouldFetch = refresh || cachedPage == null || cachedPage.isStale
        if (!shouldFetch) {
            observeSnapshots(resourceType, page, connectivity).collect { snapshot ->
                send(AppResult.Success(snapshot))
            }
            return@channelFlow
        }

        launch {
            when (val result = fetchPage(resourceType, page)) {
                is AppResult.Success -> readSnapshot(resourceType, page, connectivity)?.let { snapshot ->
                    send(AppResult.Success(snapshot))
                }
                is AppResult.Failure -> {
                    if (hasCache) {
                        readSnapshot(resourceType, page, connectivity, forceStale = true)?.let { snapshot ->
                            send(AppResult.Success(snapshot))
                        }
                    } else {
                        send(AppResult.Failure(result.error))
                    }
                }
            }
        }

        observeSnapshots(resourceType, page, connectivity).collect { snapshot ->
            send(AppResult.Success(snapshot))
        }
    }

    private fun observeSnapshots(
        resourceType: ResourceType,
        page: Int,
        connectivity: ConnectivityState,
        forceStale: Boolean = false,
    ): Flow<PageSnapshot> = observeRows(resourceType, page).mapNotNull { items ->
        val pageState = pageStateDao.get(resourceType, page)
        if (items.isEmpty() && pageState == null) {
            null
        } else {
            pageSnapshot(resourceType, page, items, pageState, connectivity, forceStale)
        }
    }

    private suspend fun readSnapshot(
        resourceType: ResourceType,
        page: Int,
        connectivity: ConnectivityState,
        forceStale: Boolean = false,
    ): PageSnapshot? {
        val items = observeRows(resourceType, page).first()
        val pageState = pageStateDao.get(resourceType, page)
        if (items.isEmpty() && pageState == null) return null
        return pageSnapshot(resourceType, page, items, pageState, connectivity, forceStale)
    }

    private fun pageSnapshot(
        resourceType: ResourceType,
        page: Int,
        items: List<SwapiResource>,
        pageState: PageStateEntity?,
        connectivity: ConnectivityState,
        forceStale: Boolean,
    ) = PageSnapshot(
        resourceType = resourceType,
        page = page,
        items = items,
        hasNext = pageState?.hasNext ?: false,
        lastSyncedAt = pageState?.fetchedAt,
        isStale = forceStale || connectivity != ConnectivityState.Online || pageState.isExpired(),
    )

    private fun PageStateEntity?.isExpired(): Boolean {
        val fetchedAt = this?.fetchedAt ?: return true
        val age = clock.millis() - fetchedAt
        return age >= PageRepository.CACHE_TTL_MILLIS
    }

    private fun observeRows(resourceType: ResourceType, page: Int): Flow<List<SwapiResource>> =
        when (resourceType) {
            ResourceType.PEOPLE -> peopleDao.observePage(page).map { entities ->
                entities.map(mapper::mapPerson)
            }
            ResourceType.FILMS -> filmsDao.observePage(page).map { entities ->
                entities.map(mapper::mapFilm)
            }
            ResourceType.PLANETS -> planetsDao.observePage(page).map { entities ->
                entities.map(mapper::mapPlanet)
            }
        }

    private suspend fun fetchPage(resourceType: ResourceType, page: Int): AppResult<Unit> = try {
        when (resourceType) {
            ResourceType.PEOPLE -> when (val result = apiClient.people(page = page)) {
                is AppResult.Success -> {
                    val fetchedAt = clock.millis()
                    val entities = result.value.results.mapNotNull { dto ->
                        val id = UrlIdParser.parse(dto.url) ?: return@mapNotNull null
                        mapper.mapPersonEntity(id, dto, page, fetchedAt)
                    }
                    peopleDao.upsertPage(
                        entities,
                        PageStateEntity.fromNext(resourceType, page, fetchedAt, result.value.next),
                    )
                    AppResult.Success(Unit)
                }
                is AppResult.Failure -> result
            }
            ResourceType.FILMS -> when (val result = apiClient.films(page = page)) {
                is AppResult.Success -> {
                    val fetchedAt = clock.millis()
                    val entities = result.value.results.mapNotNull { dto ->
                        val id = UrlIdParser.parse(dto.url) ?: return@mapNotNull null
                        mapper.mapFilmEntity(id, dto, page, fetchedAt)
                    }
                    filmsDao.upsertPage(
                        entities,
                        PageStateEntity.fromNext(resourceType, page, fetchedAt, result.value.next),
                    )
                    AppResult.Success(Unit)
                }
                is AppResult.Failure -> result
            }
            ResourceType.PLANETS -> when (val result = apiClient.planets(page = page)) {
                is AppResult.Success -> {
                    val fetchedAt = clock.millis()
                    val entities = result.value.results.mapNotNull { dto ->
                        val id = UrlIdParser.parse(dto.url) ?: return@mapNotNull null
                        mapper.mapPlanetEntity(id, dto, page, fetchedAt)
                    }
                    planetsDao.upsertPage(
                        entities,
                        PageStateEntity.fromNext(resourceType, page, fetchedAt, result.value.next),
                    )
                    AppResult.Success(Unit)
                }
                is AppResult.Failure -> result
            }
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Storage(failure))
    }
}