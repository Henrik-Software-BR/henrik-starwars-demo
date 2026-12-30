package software.henrik.starwarsdemo.domain.usecase

import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.repository.DetailRepository

class ObserveFilmDetailUseCase(
    private val repository: DetailRepository,
) {
    operator fun invoke(id: Int): Flow<AppResult<FilmDetail>> = repository.observeFilmDetail(id)
}