package software.henrik.starwarsdemo.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import software.henrik.starwarsdemo.domain.model.ResourceType

@Entity(
    tableName = "favorite",
    indices = [Index(value = ["resourceType", "addedAt"])],
)
data class FavoriteEntity(
    @PrimaryKey val localId: String,
    val resourceType: ResourceType,
    val addedAt: Long,
)