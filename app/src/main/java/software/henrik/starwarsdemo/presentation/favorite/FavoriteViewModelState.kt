package software.henrik.starwarsdemo.presentation.favorite

import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType

sealed interface FavoriteViewModelState {
    val pendingIds: Set<ResourceId>

    data class Loading(
        override val pendingIds: Set<ResourceId> = emptySet(),
    ) : FavoriteViewModelState

    data class Content(
        val groups: Map<ResourceType, List<ResourceId>>,
        override val pendingIds: Set<ResourceId> = emptySet(),
        val labels: Map<ResourceId, String?> = emptyMap(),
    ) : FavoriteViewModelState

    data class Error(
        override val pendingIds: Set<ResourceId> = emptySet(),
    ) : FavoriteViewModelState
}