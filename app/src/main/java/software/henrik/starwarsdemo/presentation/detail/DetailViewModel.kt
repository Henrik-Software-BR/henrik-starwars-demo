package software.henrik.starwarsdemo.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.usecase.ObserveFilmDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePersonDetailUseCase
import software.henrik.starwarsdemo.domain.usecase.ObservePlanetDetailUseCase

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val observePersonDetail: ObservePersonDetailUseCase,
    private val observeFilmDetail: ObserveFilmDetailUseCase,
    private val observePlanetDetail: ObservePlanetDetailUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    private var activeObservation: Job? = null
    private var lastRequest: DetailRequest? = null

    fun load(resourceType: ResourceType, remoteId: String) {
        val request = DetailRequest(resourceType, remoteId)
        lastRequest = request
        observe(request)
    }

    fun retry() {
        lastRequest?.let(::observe)
    }

    private fun observe(request: DetailRequest) {
        activeObservation?.cancel()
        val remoteId = request.remoteId.toIntOrNull()
        if (remoteId == null) {
            _state.value = DetailUiState.Error
            return
        }

        _state.value = DetailUiState.Loading
        activeObservation = viewModelScope.launch {
            try {
                when (request.resourceType) {
                    ResourceType.PEOPLE -> observePersonDetail(remoteId).collect { result ->
                        _state.value = when (result) {
                            is AppResult.Success -> DetailUiState.PersonContent(result.value)
                            is AppResult.Failure -> DetailUiState.Error
                        }
                    }
                    ResourceType.FILMS -> observeFilmDetail(remoteId).collect { result ->
                        _state.value = when (result) {
                            is AppResult.Success -> DetailUiState.FilmContent(result.value)
                            is AppResult.Failure -> DetailUiState.Error
                        }
                    }
                    ResourceType.PLANETS -> observePlanetDetail(remoteId).collect { result ->
                        _state.value = when (result) {
                            is AppResult.Success -> DetailUiState.PlanetContent(result.value)
                            is AppResult.Failure -> DetailUiState.Error
                        }
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                _state.value = DetailUiState.Error
            }
        }
    }

    private data class DetailRequest(
        val resourceType: ResourceType,
        val remoteId: String,
    )
}