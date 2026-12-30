package software.henrik.starwarsdemo.data.local.db

import androidx.room.Entity
import software.henrik.starwarsdemo.domain.model.ResourceType

@Entity(tableName = "page_state", primaryKeys = ["resourceType", "page"])
data class PageStateEntity(
    val resourceType: ResourceType,
    val page: Int,
    val fetchedAt: Long,
    val hasNext: Boolean,
) {
    companion object {
        fun fromNext(
            resourceType: ResourceType,
            page: Int,
            fetchedAt: Long,
            next: String?,
        ) = PageStateEntity(
            resourceType = resourceType,
            page = page,
            fetchedAt = fetchedAt,
            hasNext = next != null,
        )
    }
}