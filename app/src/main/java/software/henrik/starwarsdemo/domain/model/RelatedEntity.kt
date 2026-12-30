package software.henrik.starwarsdemo.domain.model

sealed interface RelatedEntity {
    val id: ResourceId

    data class Resolving(override val id: ResourceId) : RelatedEntity

    data class Available(val resource: SwapiResource) : RelatedEntity {
        override val id: ResourceId
            get() = resource.id
    }

    data class Unavailable(override val id: ResourceId) : RelatedEntity
}