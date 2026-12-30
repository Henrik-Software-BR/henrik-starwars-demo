package software.henrik.starwarsdemo.domain.model

import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState

data class SearchCategoryResult(
    val matches: List<SearchMatch>,
    val failure: AppError? = null,
)

data class GlobalSearchResults(
    val query: String,
    val categories: Map<ResourceType, SearchCategoryResult>,
    val connectivity: ConnectivityState,
) {
    val isEmpty: Boolean
        get() = categories.isNotEmpty() && categories.values.all { it.matches.isEmpty() && it.failure == null }
}