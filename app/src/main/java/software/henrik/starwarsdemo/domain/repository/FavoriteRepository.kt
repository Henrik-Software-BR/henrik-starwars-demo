package software.henrik.starwarsdemo.domain.repository

import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.domain.model.Favorite
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType

interface FavoriteRepository {
    fun observeByType(type: ResourceType): Flow<List<Favorite>>
    suspend fun getById(id: ResourceId): Favorite?
    suspend fun getLocalLabel(id: ResourceId): String? = null
    suspend fun upsert(favorite: Favorite)
    suspend fun delete(id: ResourceId)
}