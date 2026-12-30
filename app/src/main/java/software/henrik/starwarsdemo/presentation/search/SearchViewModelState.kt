package software.henrik.starwarsdemo.presentation.search

import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.domain.model.GlobalSearchResults

sealed interface SearchViewModelState {
    data object Idle : SearchViewModelState

    data class Searching(val query: String) : SearchViewModelState

    data class Results(val results: GlobalSearchResults) : SearchViewModelState

    data class Error(
        val query: String,
        val error: AppError,
        val canRetry: Boolean = true,
    ) : SearchViewModelState
}