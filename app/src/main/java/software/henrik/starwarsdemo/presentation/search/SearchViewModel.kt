package software.henrik.starwarsdemo.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.usecase.GlobalSearchUseCase
import software.henrik.starwarsdemo.domain.util.SearchQueryNormalizer

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val globalSearch: GlobalSearchUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<SearchViewModelState>(SearchViewModelState.Idle)
    val state: StateFlow<SearchViewModelState> = _state.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private var searchJob: Job? = null
    private var currentQuery: String? = null
    private var generation = 0L

    fun onQueryChanged(query: String) {
        _query.value = query
        generation++
        val currentGeneration = generation
        searchJob?.cancel()
        val normalizedQuery = SearchQueryNormalizer.normalize(query)
        if (normalizedQuery.length < GlobalSearchUseCase.MIN_QUERY_LENGTH) {
            currentQuery = null
            _state.value = SearchViewModelState.Idle
            return
        }

        currentQuery = normalizedQuery
        _state.value = SearchViewModelState.Searching(query)
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            performSearch(normalizedQuery, currentGeneration)
        }
    }

    fun retry() {
        val query = currentQuery ?: return
        generation++
        val currentGeneration = generation
        searchJob?.cancel()
        _state.value = SearchViewModelState.Searching(query)
        searchJob = viewModelScope.launch {
            performSearch(query, currentGeneration)
        }
    }

    private suspend fun performSearch(query: String, currentGeneration: Long) {
        val result = try {
            globalSearch(query)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: Exception) {
            AppResult.Failure(AppError.Unknown(failure))
        }
        if (currentGeneration != generation) return
        _state.value = when (result) {
            is AppResult.Success -> SearchViewModelState.Results(result.value)
            is AppResult.Failure -> SearchViewModelState.Error(query, result.error)
        }
    }

    companion object {
        const val DEBOUNCE_MILLIS = 350L
    }
}