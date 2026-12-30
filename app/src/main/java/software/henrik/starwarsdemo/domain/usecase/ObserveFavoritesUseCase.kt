package software.henrik.starwarsdemo.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.repository.FavoriteRepository
import javax.inject.Inject

class ObserveFavoritesUseCase @Inject constructor(
    private val repository: FavoriteRepository,
) {
    operator fun invoke(): Flow<Map<ResourceType, List<ResourceId>>> = combine(
        repository.observeByType(ResourceType.PEOPLE),
        repository.observeByType(ResourceType.FILMS),
        repository.observeByType(ResourceType.PLANETS),
    ) { people, films, planets ->
        mapOf(
            ResourceType.PEOPLE to people.map { it.id },
            ResourceType.FILMS to films.map { it.id },
            ResourceType.PLANETS to planets.map { it.id },
        )
    }
}