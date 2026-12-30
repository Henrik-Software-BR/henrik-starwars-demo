package software.henrik.starwarsdemo.domain.model

data class ResourceId(
    val type: ResourceType,
    val remoteId: Int,
) {
    val localId: String
        get() = "${type.path}:$remoteId"
}