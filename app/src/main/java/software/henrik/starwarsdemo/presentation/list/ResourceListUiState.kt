package software.henrik.starwarsdemo.presentation.list

import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.SwapiResource

sealed interface ResourceListUiState {
    data object Loading : ResourceListUiState

    data class Content(
        val items: List<SwapiResource>,
        val favoriteIds: Set<ResourceId> = emptySet(),
        val isOffline: Boolean = false,
        val isStale: Boolean = false,
        val lastSyncedAt: String? = null,
        val hasNextPage: Boolean = false,
        val isLoadingNextPage: Boolean = false,
        val isRefreshing: Boolean = false,
        val hasPaginationError: Boolean = false,
    ) : ResourceListUiState

    data class Empty(
        val isOffline: Boolean = false,
        val isStale: Boolean = false,
        val lastSyncedAt: String? = null,
    ) : ResourceListUiState

    data class Error(
        val isOffline: Boolean,
    ) : ResourceListUiState
}