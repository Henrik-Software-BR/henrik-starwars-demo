package software.henrik.starwarsdemo.domain.model

data class Person(
    override val id: ResourceId,
    val name: String?,
    val heightCm: Int?,
    val massKg: Double?,
    val birthYear: String?,
    val gender: String?,
    val homeworldId: ResourceId?,
    val filmIds: List<ResourceId>,
) : SwapiResource {
    override val displayName: String?
        get() = name
}