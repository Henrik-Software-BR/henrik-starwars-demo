package software.henrik.starwarsdemo.domain.usecase

import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.repository.DetailRepository

class ObservePersonDetailUseCase(
    private val repository: DetailRepository,
) {
    operator fun invoke(id: Int): Flow<AppResult<PersonDetail>> = repository.observePersonDetail(id)
}