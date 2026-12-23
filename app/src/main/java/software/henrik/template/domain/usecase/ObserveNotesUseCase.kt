package software.henrik.template.domain.usecase

import kotlinx.coroutines.flow.Flow
import software.henrik.template.domain.model.Note
import software.henrik.template.domain.repository.NoteRepository
import javax.inject.Inject

class ObserveNotesUseCase @Inject constructor(
    private val repository: NoteRepository,
) {
    operator fun invoke(): Flow<List<Note>> = repository.observeNotes()
}
