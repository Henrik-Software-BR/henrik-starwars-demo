package software.henrik.template.domain.usecase

import software.henrik.template.core.result.AppError
import software.henrik.template.core.result.AppResult
import software.henrik.template.domain.model.Note
import software.henrik.template.domain.repository.NoteRepository
import javax.inject.Inject

class SaveNoteUseCase @Inject constructor(
    private val repository: NoteRepository,
) {
    suspend operator fun invoke(note: Note): AppResult<Unit> {
        if (note.title.isBlank()) {
            return AppResult.Failure(AppError.Validation("title", "Título obrigatório"))
        }
        if (note.title.length > 120) {
            return AppResult.Failure(AppError.Validation("title", "Máximo de 120 caracteres"))
        }
        return repository.save(note)
    }
}
