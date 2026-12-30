package software.henrik.starwarsdemo.domain.usecase

import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.SearchResults
import software.henrik.starwarsdemo.domain.repository.SearchRepository

class SearchLocalUseCase(
    private val repository: SearchRepository,
) {
    suspend operator fun invoke(query: String, forceStale: Boolean = false): AppResult<SearchResults> =
        repository.searchLocal(query, forceStale)
}