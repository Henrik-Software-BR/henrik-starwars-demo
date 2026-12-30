package software.henrik.starwarsdemo.domain.usecase

import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import javax.inject.Inject

class ResolveFavoriteLabelsUseCase @Inject constructor(
    private val repository: FavoriteRepository,
) {
    suspend operator fun invoke(ids: List<ResourceId>): Map<ResourceId, String?> {
        val labels = mutableMapOf<ResourceId, String?>()
        ids.distinct().forEach { id -> labels[id] = repository.getLocalLabel(id) }
        return labels
    }
}