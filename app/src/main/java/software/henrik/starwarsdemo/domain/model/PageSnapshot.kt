package software.henrik.starwarsdemo.domain.model

data class PageSnapshot(
    val resourceType: ResourceType,
    val page: Int,
    val items: List<SwapiResource>,
    val hasNext: Boolean,
    val lastSyncedAt: Long?,
    val isStale: Boolean,
)