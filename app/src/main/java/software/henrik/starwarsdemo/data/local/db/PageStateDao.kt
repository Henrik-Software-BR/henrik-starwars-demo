package software.henrik.starwarsdemo.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import software.henrik.starwarsdemo.domain.model.ResourceType

@Dao
interface PageStateDao {
    @Query("SELECT * FROM page_state WHERE resourceType = :resourceType AND page = :page")
    suspend fun get(resourceType: ResourceType, page: Int): PageStateEntity?

    @Upsert
    suspend fun upsert(entity: PageStateEntity)
}