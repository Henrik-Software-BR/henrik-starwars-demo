package software.henrik.starwarsdemo.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.domain.model.ResourceType

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite WHERE localId = :localId LIMIT 1")
    suspend fun getById(localId: String): FavoriteEntity?

    @Query("SELECT * FROM favorite WHERE resourceType = :resourceType ORDER BY addedAt DESC")
    fun observeByType(resourceType: ResourceType): Flow<List<FavoriteEntity>>

    @Upsert
    suspend fun upsertAll(entities: List<FavoriteEntity>)

    @Upsert
    suspend fun upsert(entity: FavoriteEntity)

    @Query("DELETE FROM favorite WHERE localId = :localId")
    suspend fun delete(localId: String)
}