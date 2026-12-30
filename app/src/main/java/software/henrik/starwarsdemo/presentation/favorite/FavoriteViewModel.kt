package software.henrik.starwarsdemo.presentation.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.usecase.ObserveFavoritesUseCase
import software.henrik.starwarsdemo.domain.usecase.ResolveFavoriteLabelsUseCase
import software.henrik.starwarsdemo.domain.usecase.ToggleFavoriteUseCase
import javax.inject.Inject

@HiltViewModel
class FavoriteViewModel @Inject constructor(
    private val observeFavorites: ObserveFavoritesUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val resolveFavoriteLabels: ResolveFavoriteLabelsUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow<FavoriteViewModelState>(FavoriteViewModelState.Loading())
    val state: StateFlow<FavoriteViewModelState> = _state.asStateFlow()

    private val pendingIds = mutableSetOf<ResourceId>()

    init {
        viewModelScope.launch {
            observeFavorites()
                .catch { _state.value = FavoriteViewModelState.Error(pendingIds.toSet()) }
                .collect { groups ->
                    val labels = try {
                        resolveFavoriteLabels(groups.values.flatten())
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        _state.value = FavoriteViewModelState.Error(pendingIds.toSet())
                        return@collect
                    }
                    _state.value = FavoriteViewModelState.Content(groups, pendingIds.toSet(), labels)
                }
        }
    }

    fun toggle(id: ResourceId) {
        if (!pendingIds.add(id)) return
        publishPendingIds()

        viewModelScope.launch {
            try {
                toggleFavorite(id)
            } finally {
                pendingIds.remove(id)
                publishPendingIds()
            }
        }
    }

    private fun publishPendingIds() {
        val ids = pendingIds.toSet()
        _state.value = when (val current = _state.value) {
            is FavoriteViewModelState.Loading -> current.copy(pendingIds = ids)
            is FavoriteViewModelState.Content -> current.copy(pendingIds = ids)
            is FavoriteViewModelState.Error -> current.copy(pendingIds = ids)
        }
    }
}