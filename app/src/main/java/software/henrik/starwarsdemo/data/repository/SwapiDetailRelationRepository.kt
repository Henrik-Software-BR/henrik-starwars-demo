package software.henrik.starwarsdemo.data.repository

import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import software.henrik.starwarsdemo.data.mapper.SwapiMapper
import software.henrik.starwarsdemo.data.remote.SwapiApiClient
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.DetailRelationRepository

@Singleton
class SwapiDetailRelationRepository @Inject constructor(
    private val peopleDao: PeopleDao,
    private val filmsDao: FilmsDao,
    private val planetsDao: PlanetsDao,
    private val apiClient: SwapiApiClient,
    private val mapper: SwapiMapper,
    private val connectivityMonitor: ConnectivityMonitor,
    private val clock: Clock,
) : DetailRelationRepository {
    override suspend fun resolve(id: ResourceId): RelatedEntity = try {
        readCached(id)?.let { return RelatedEntity.Available(it) }
        if (connectivityMonitor.states.first() != ConnectivityState.Online) {
            return RelatedEntity.Unavailable(id)
        }

        fetchAndPersist(id)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        RelatedEntity.Unavailable(id)
    }

    private suspend fun readCached(id: ResourceId) = when (id.type) {
        ResourceType.PEOPLE -> peopleDao.getById(id.localId)?.let(mapper::mapPerson)
        ResourceType.FILMS -> filmsDao.getById(id.localId)?.let(mapper::mapFilm)
        ResourceType.PLANETS -> planetsDao.getById(id.localId)?.let(mapper::mapPlanet)
    }

    private suspend fun fetchAndPersist(id: ResourceId): RelatedEntity = when (id.type) {
        ResourceType.PEOPLE -> when (val result = apiClient.person(id.remoteId)) {
            is software.henrik.starwarsdemo.core.result.AppResult.Success -> {
                peopleDao.upsertSearch(
                    mapper.mapPersonEntity(id.remoteId, result.value, page = null, fetchedAt = clock.millis()),
                )
                readCached(id)?.let(RelatedEntity::Available) ?: RelatedEntity.Unavailable(id)
            }
            is software.henrik.starwarsdemo.core.result.AppResult.Failure -> RelatedEntity.Unavailable(id)
        }
        ResourceType.FILMS -> when (val result = apiClient.film(id.remoteId)) {
            is software.henrik.starwarsdemo.core.result.AppResult.Success -> {
                filmsDao.upsertSearch(
                    mapper.mapFilmEntity(id.remoteId, result.value, page = null, fetchedAt = clock.millis()),
                )
                readCached(id)?.let(RelatedEntity::Available) ?: RelatedEntity.Unavailable(id)
            }
            is software.henrik.starwarsdemo.core.result.AppResult.Failure -> RelatedEntity.Unavailable(id)
        }
        ResourceType.PLANETS -> when (val result = apiClient.planet(id.remoteId)) {
            is software.henrik.starwarsdemo.core.result.AppResult.Success -> {
                planetsDao.upsertSearch(
                    mapper.mapPlanetEntity(id.remoteId, result.value, page = null, fetchedAt = clock.millis()),
                )
                readCached(id)?.let(RelatedEntity::Available) ?: RelatedEntity.Unavailable(id)
            }
            is software.henrik.starwarsdemo.core.result.AppResult.Failure -> RelatedEntity.Unavailable(id)
        }
    }
}