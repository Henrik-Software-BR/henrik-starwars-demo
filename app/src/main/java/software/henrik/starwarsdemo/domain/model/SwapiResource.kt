package software.henrik.starwarsdemo.domain.model

sealed interface SwapiResource {
    val id: ResourceId
    val displayName: String?
}