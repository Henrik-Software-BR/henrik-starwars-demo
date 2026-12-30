package software.henrik.starwarsdemo.domain.model

enum class ResourceType(val path: String) {
    PEOPLE("people"),
    FILMS("films"),
    PLANETS("planets"),
}