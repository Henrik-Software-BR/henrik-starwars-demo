package software.henrik.starwarsdemo.data.repository

import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.data.local.db.FilmEntity
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PersonEntity
import software.henrik.starwarsdemo.data.local.db.PlanetEntity
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import software.henrik.starwarsdemo.data.mapper.SwapiMapper
import software.henrik.starwarsdemo.data.remote.SwapiApiClient
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityMonitor
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.PlanetDetail
import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.DetailRepository
import software.henrik.starwarsdemo.domain.usecase.ResolveRelatedEntities

@Singleton
class SwapiDetailRepository @Inject constructor(
    private val peopleDao: PeopleDao,
    private val filmsDao: FilmsDao,
    private val planetsDao: PlanetsDao,
    private val apiClient: SwapiApiClient,
    private val mapper: SwapiMapper,
    private val connectivityMonitor: ConnectivityMonitor,
    private val resolveRelatedEntities: ResolveRelatedEntities,
    private val clock: Clock,
) : DetailRepository {
    override fun observePersonDetail(id: Int): Flow<AppResult<PersonDetail>> = observeDetail(
        localId = ResourceId(ResourceType.PEOPLE, id).localId,
        read = { peopleDao.getById(ResourceId(ResourceType.PEOPLE, id).localId) },
        observe = { peopleDao.observeById(ResourceId(ResourceType.PEOPLE, id).localId) },
        fetch = { fetchPerson(id) },
        pending = { entity -> personDetail(entity, resolving(entity)) },
        resolve = { entity -> personDetail(entity, resolve(entity)) },
    )

    override fun observeFilmDetail(id: Int): Flow<AppResult<FilmDetail>> = observeDetail(
        localId = ResourceId(ResourceType.FILMS, id).localId,
        read = { filmsDao.getById(ResourceId(ResourceType.FILMS, id).localId) },
        observe = { filmsDao.observeById(ResourceId(ResourceType.FILMS, id).localId) },
        fetch = { fetchFilm(id) },
        pending = { entity -> filmDetail(entity, resolving(entity)) },
        resolve = { entity -> filmDetail(entity, resolve(entity)) },
    )

    override fun observePlanetDetail(id: Int): Flow<AppResult<PlanetDetail>> = observeDetail(
        localId = ResourceId(ResourceType.PLANETS, id).localId,
        read = { planetsDao.getById(ResourceId(ResourceType.PLANETS, id).localId) },
        observe = { planetsDao.observeById(ResourceId(ResourceType.PLANETS, id).localId) },
        fetch = { fetchPlanet(id) },
        pending = { entity -> planetDetail(entity, resolving(entity)) },
        resolve = { entity -> planetDetail(entity, resolve(entity)) },
    )

    private fun <Entity : Any, Detail : Any> observeDetail(
        localId: String,
        read: suspend () -> Entity?,
        observe: () -> Flow<Entity?>,
        fetch: suspend () -> AppResult<Unit>,
        pending: (Entity) -> Detail,
        resolve: suspend (Entity) -> Detail,
    ): Flow<AppResult<Detail>> = flow {
        if (read() == null) {
            if (connectivityMonitor.states.first() != ConnectivityState.Online) {
                emit(AppResult.Failure(AppError.Network(retryable = true)))
                return@flow
            }
            when (val result = fetch()) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> if (read() == null) {
                    emit(AppResult.Failure(result.error))
                    return@flow
                }
            }
        }

        observe().collect { entity ->
            if (entity == null) {
                emit(AppResult.Failure(AppError.NotFound(localId)))
            } else {
                emit(AppResult.Success(pending(entity)))
                emit(AppResult.Success(resolve(entity)))
            }
        }
    }.catch { failure ->
        if (failure is CancellationException) throw failure
        emit(AppResult.Failure(AppError.Storage(failure)))
    }

    private fun resolving(entity: PersonEntity): List<RelatedEntity> = relatedIds(entity).map(RelatedEntity::Resolving)

    private fun resolving(entity: FilmEntity): List<RelatedEntity> = relatedIds(entity).map(RelatedEntity::Resolving)

    private fun resolving(entity: PlanetEntity): List<RelatedEntity> = relatedIds(entity).map(RelatedEntity::Resolving)

    private suspend fun resolve(entity: PersonEntity): List<RelatedEntity> =
        resolveRelatedEntities(relatedIds(entity))

    private suspend fun resolve(entity: FilmEntity): List<RelatedEntity> =
        resolveRelatedEntities(relatedIds(entity))

    private suspend fun resolve(entity: PlanetEntity): List<RelatedEntity> =
        resolveRelatedEntities(relatedIds(entity))

    private fun relatedIds(entity: PersonEntity): List<ResourceId> {
        val person = mapper.mapPerson(entity)
        return listOfNotNull(person.homeworldId) + person.filmIds
    }

    private fun relatedIds(entity: FilmEntity): List<ResourceId> {
        val film = mapper.mapFilm(entity)
        return film.characterIds + film.planetIds
    }

    private fun relatedIds(entity: PlanetEntity): List<ResourceId> {
        val planet = mapper.mapPlanet(entity)
        return planet.residentIds + planet.filmIds
    }

    private fun personDetail(entity: PersonEntity, related: List<RelatedEntity>): PersonDetail {
        val person = mapper.mapPerson(entity)
        val hasHomeworld = person.homeworldId != null
        return PersonDetail(
            person = person,
            homeworld = if (hasHomeworld) related.first() else null,
            films = related.drop(if (hasHomeworld) 1 else 0),
        )
    }

    private fun filmDetail(entity: FilmEntity, related: List<RelatedEntity>): FilmDetail {
        val film = mapper.mapFilm(entity)
        return FilmDetail(
            film = film,
            characters = related.take(film.characterIds.size),
            planets = related.drop(film.characterIds.size),
        )
    }

    private fun planetDetail(entity: PlanetEntity, related: List<RelatedEntity>): PlanetDetail {
        val planet = mapper.mapPlanet(entity)
        return PlanetDetail(
            planet = planet,
            residents = related.take(planet.residentIds.size),
            films = related.drop(planet.residentIds.size),
        )
    }

    private suspend fun fetchPerson(id: Int): AppResult<Unit> = try {
        when (val result = apiClient.person(id)) {
            is AppResult.Success -> {
                peopleDao.upsertSearch(
                    mapper.mapPersonEntity(id, result.value, page = null, fetchedAt = clock.millis()),
                )
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> result
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Storage(failure))
    }

    private suspend fun fetchFilm(id: Int): AppResult<Unit> = try {
        when (val result = apiClient.film(id)) {
            is AppResult.Success -> {
                filmsDao.upsertSearch(
                    mapper.mapFilmEntity(id, result.value, page = null, fetchedAt = clock.millis()),
                )
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> result
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Storage(failure))
    }

    private suspend fun fetchPlanet(id: Int): AppResult<Unit> = try {
        when (val result = apiClient.planet(id)) {
            is AppResult.Success -> {
                planetsDao.upsertSearch(
                    mapper.mapPlanetEntity(id, result.value, page = null, fetchedAt = clock.millis()),
                )
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> result
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Exception) {
        AppResult.Failure(AppError.Storage(failure))
    }
}