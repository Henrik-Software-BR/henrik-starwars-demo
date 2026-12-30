package software.henrik.starwarsdemo.domain.usecase

import software.henrik.starwarsdemo.domain.model.Favorite
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import java.time.Clock
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: FavoriteRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(id: ResourceId) {
        if (repository.getById(id) == null) {
            repository.upsert(Favorite(id, clock.millis()))
        } else {
            repository.delete(id)
        }
    }
}