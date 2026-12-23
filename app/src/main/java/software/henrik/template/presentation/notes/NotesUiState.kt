package software.henrik.template.presentation.notes

import software.henrik.template.domain.model.Note

sealed interface NotesUiState {
    data object Loading : NotesUiState
    data object Empty : NotesUiState
    data class Content(val notes: List<Note>, val syncing: Boolean = false) : NotesUiState
    data class Error(val message: String, val retryable: Boolean) : NotesUiState
}
