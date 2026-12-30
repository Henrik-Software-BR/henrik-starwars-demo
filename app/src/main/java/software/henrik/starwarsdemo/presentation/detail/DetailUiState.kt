package software.henrik.starwarsdemo.presentation.detail

import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.PlanetDetail

sealed interface DetailUiState {
    data object Loading : DetailUiState

    data class PersonContent(val detail: PersonDetail) : DetailUiState

    data class FilmContent(val detail: FilmDetail) : DetailUiState

    data class PlanetContent(val detail: PlanetDetail) : DetailUiState

    data object Error : DetailUiState
}