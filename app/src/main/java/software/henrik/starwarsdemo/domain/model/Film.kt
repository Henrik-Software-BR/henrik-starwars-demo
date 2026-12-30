package software.henrik.starwarsdemo.domain.model

data class Film(
    override val id: ResourceId,
    val title: String?,
    val episodeId: Int,
    val openingCrawl: String?,
    val director: String?,
    val producer: String?,
    val releaseDate: String?,
    val characterIds: List<ResourceId>,
    val planetIds: List<ResourceId>,
) : SwapiResource {
    override val displayName: String?
        get() = title
}