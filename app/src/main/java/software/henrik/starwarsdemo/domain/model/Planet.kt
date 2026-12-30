package software.henrik.starwarsdemo.domain.model

data class Planet(
    override val id: ResourceId,
    val name: String?,
    val rotationPeriodHours: Int?,
    val orbitalPeriodDays: Int?,
    val diameterKm: Int?,
    val climate: String?,
    val gravity: String?,
    val terrain: String?,
    val surfaceWaterPercent: Double?,
    val population: Long?,
    val residentIds: List<ResourceId>,
    val filmIds: List<ResourceId>,
) : SwapiResource {
    override val displayName: String?
        get() = name
}