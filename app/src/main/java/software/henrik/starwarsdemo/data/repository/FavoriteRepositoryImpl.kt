package software.henrik.starwarsdemo.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import software.henrik.starwarsdemo.data.local.db.FavoriteDao
import software.henrik.starwarsdemo.data.local.db.FavoriteEntity
import software.henrik.starwarsdemo.data.local.db.FilmsDao
import software.henrik.starwarsdemo.data.local.db.PeopleDao
import software.henrik.starwarsdemo.data.local.db.PlanetsDao
import software.henrik.starwarsdemo.domain.model.Favorite
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import javax.inject.Inject

class FavoriteRepositoryImpl @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val peopleDao: PeopleDao,
    private val filmsDao: FilmsDao,
    private val planetsDao: PlanetsDao,
) : FavoriteRepository {
    override fun observeByType(type: ResourceType): Flow<List<Favorite>> =
        favoriteDao.observeByType(type).map { favorites -> favorites.map { it.toDomain() } }

    override suspend fun getById(id: ResourceId): Favorite? =
        favoriteDao.getById(id.localId)?.toDomain()

    override suspend fun getLocalLabel(id: ResourceId): String? = when (id.type) {
        ResourceType.PEOPLE -> peopleDao.getById(id.localId)?.name
        ResourceType.FILMS -> filmsDao.getById(id.localId)?.title
        ResourceType.PLANETS -> planetsDao.getById(id.localId)?.name
    }?.trim()?.takeIf(String::isNotEmpty)

    override suspend fun upsert(favorite: Favorite) {
        favoriteDao.upsert(favorite.toEntity())
    }

    override suspend fun delete(id: ResourceId) {
        favoriteDao.delete(id.localId)
    }

    private fun FavoriteEntity.toDomain() = Favorite(
        id = ResourceId(resourceType, localId.substringAfterLast(':').toInt()),
        addedAt = addedAt,
    )

    private fun Favorite.toEntity() = FavoriteEntity(
        localId = id.localId,
        resourceType = id.type,
        addedAt = addedAt,
    )
}