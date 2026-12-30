package software.henrik.starwarsdemo.domain.usecase

import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.PlanetDetail
import software.henrik.starwarsdemo.domain.repository.DetailRepository

class ObservePlanetDetailUseCase(
    private val repository: DetailRepository,
) {
    operator fun invoke(id: Int): Flow<AppResult<PlanetDetail>> = repository.observePlanetDetail(id)
}