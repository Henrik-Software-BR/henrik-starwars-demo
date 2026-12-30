package software.henrik.starwarsdemo.domain.repository

import kotlinx.coroutines.flow.Flow
import software.henrik.starwarsdemo.core.result.AppResult
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.PlanetDetail

interface DetailRepository {
    fun observePersonDetail(id: Int): Flow<AppResult<PersonDetail>>

    fun observeFilmDetail(id: Int): Flow<AppResult<FilmDetail>>

    fun observePlanetDetail(id: Int): Flow<AppResult<PlanetDetail>>
}