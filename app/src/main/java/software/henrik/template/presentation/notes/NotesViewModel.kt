package software.henrik.template.presentation.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import software.henrik.template.core.result.AppError
import software.henrik.template.core.result.AppResult
import software.henrik.template.domain.model.Note
import software.henrik.template.domain.usecase.ObserveNotesUseCase
import software.henrik.template.domain.usecase.SaveNoteUseCase
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val observeNotes: ObserveNotesUseCase,
    private val saveNote: SaveNoteUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<NotesUiState>(NotesUiState.Loading)
    val uiState: StateFlow<NotesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeNotes()
                .onEach { notes ->
                    _uiState.value = if (notes.isEmpty()) NotesUiState.Empty
                    else NotesUiState.Content(notes)
                }
                .catch { _uiState.value = NotesUiState.Error("Falha ao carregar", retryable = true) }
                .collect {}
        }
    }

    fun create(title: String) {
        viewModelScope.launch {
            val note = Note(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                body = "",
                updatedAt = Instant.now(),
            )
            when (val result = saveNote(note)) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> _uiState.value = NotesUiState.Error(
                    message = (result.error as? AppError.Validation)?.reason ?: "Erro ao salvar",
                    retryable = false,
                )
            }
        }
    }
}
