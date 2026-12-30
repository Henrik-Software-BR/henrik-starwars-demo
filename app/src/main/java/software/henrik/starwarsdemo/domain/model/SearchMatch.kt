package software.henrik.starwarsdemo.domain.model

data class SearchMatch(
    val resource: SwapiResource,
    val isStale: Boolean,
)