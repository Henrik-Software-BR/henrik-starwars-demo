package software.henrik.starwarsdemo.data.repository

import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.local.db.FilmEntity
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PersonEntity
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PlanetEntity
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import software.henrik.starwarsdemo.data.mapper.SwapiMapper
import software.henrik.starwarsdemo.data.remote.SwapiApiClient
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchMatch
import software.henrik.starwarsdemo.domain.model.SearchResults
import software.henrik.starwarsdemo.domain.model.SwapiResource
import software.henrik.starwarsdemo.domain.repository.SearchRepository
import software.henrik.starwarsdemo.domain.util.UrlIdParser

@Singleton
class SwapiSearchRepository @Inject constructor(
    private val peopleDao: PeopleDao,
    private val filmsDao: FilmsDao,
    private val planetsDao: PlanetsDao,
    private val apiClient: SwapiApiClient,
    private val mapper: SwapiMapper,
    private val connectivityMonitor: ConnectivityMonitor,
    private val clock: Clock,
) : SearchRepository {
    override suspend fun searchLocal(query: String, forceStale: Boolean): AppResult<SearchResults> = try {
        val now = clock.millis()
        val offline = connectivityMonitor.states.first() != ConnectivityState.Online
        val matches = mapOf(
            ResourceType.PEOPLE to peopleDao.searchLocal(query).map { entity ->
                SearchMatch(mapper.mapPerson(entity), forceStale || offline || entity.isExpired(now))
            },
            ResourceType.FILMS to filmsDao.searchLocal(query).map { entity ->
                SearchMatch(mapper.mapFilm(entity), forceStale || offline || entity.isExpired(now))
            },
            ResourceType.PLANETS to planetsDao.searchLocal(query).map { entity ->
                SearchMatch(mapper.mapPlanet(entity), forceStale || offline || entity.isExpired(now))
            },
        )
        AppResult.Success(SearchResults(matches))
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Storage(failure))
    }

    override suspend fun searchRemote(
        resourceType: ResourceType,
        query: String,
    ): AppResult<List<SwapiResource>> = try {
        if (connectivityMonitor.states.first() != ConnectivityState.Online) {
            AppResult.Failure(AppError.Network(retryable = true))
        } else {
            when (resourceType) {
                ResourceType.PEOPLE -> searchPeople(query)
                ResourceType.FILMS -> searchFilms(query)
                ResourceType.PLANETS -> searchPlanets(query)
            }
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Storage(failure))
    }

    private suspend fun searchPeople(query: String): AppResult<List<SwapiResource>> =
        when (val result = apiClient.people(search = query)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val fetchedAt = clock.millis()
                val entities = result.value.results.mapNotNull { dto ->
                    val id = UrlIdParser.parse(dto.url) ?: return@mapNotNull null
                    mapper.mapPersonEntity(id, dto, page = null, fetchedAt = fetchedAt)
                }
                peopleDao.upsertSearch(entities)
                AppResult.Success(entities.mapNotNull { entity ->
                    peopleDao.getById(entity.localId)?.let(mapper::mapPerson)
                })
            }
        }

    private suspend fun searchFilms(query: String): AppResult<List<SwapiResource>> =
        when (val result = apiClient.films(search = query)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val fetchedAt = clock.millis()
                val entities = result.value.results.mapNotNull { dto ->
                    val id = UrlIdParser.parse(dto.url) ?: return@mapNotNull null
                    mapper.mapFilmEntity(id, dto, page = null, fetchedAt = fetchedAt)
                }
                filmsDao.upsertSearch(entities)
                AppResult.Success(entities.mapNotNull { entity ->
                    filmsDao.getById(entity.localId)?.let(mapper::mapFilm)
                })
            }
        }

    private suspend fun searchPlanets(query: String): AppResult<List<SwapiResource>> =
        when (val result = apiClient.planets(search = query)) {
            is AppResult.Failure -> result
            is AppResult.Success -> {
                val fetchedAt = clock.millis()
                val entities = result.value.results.mapNotNull { dto ->
                    val id = UrlIdParser.parse(dto.url) ?: return@mapNotNull null
                    mapper.mapPlanetEntity(id, dto, page = null, fetchedAt = fetchedAt)
                }
                planetsDao.upsertSearch(entities)
                AppResult.Success(entities.mapNotNull { entity ->
                    planetsDao.getById(entity.localId)?.let(mapper::mapPlanet)
                })
            }
        }

    private fun PersonEntity.isExpired(now: Long): Boolean =
        now - fetchedAt >= SearchRepository.CACHE_TTL_MILLIS

    private fun FilmEntity.isExpired(now: Long): Boolean =
        now - fetchedAt >= SearchRepository.CACHE_TTL_MILLIS

    private fun PlanetEntity.isExpired(now: Long): Boolean =
        now - fetchedAt >= SearchRepository.CACHE_TTL_MILLIS
}