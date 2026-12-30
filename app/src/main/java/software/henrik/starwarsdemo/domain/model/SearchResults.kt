package software.henrik.starwarsdemo.domain.model

data class SearchResults(
    val matches: Map<ResourceType, List<SearchMatch>>,
)