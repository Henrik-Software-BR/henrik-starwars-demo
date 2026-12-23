package software.henrik.template.domain.repository

import kotlinx.coroutines.flow.Flow
import software.henrik.template.core.result.AppResult
import software.henrik.template.domain.model.Note

interface NoteRepository {
    fun observeNotes(): Flow<List<Note>>
    suspend fun getById(id: String): AppResult<Note>
    suspend fun save(note: Note): AppResult<Unit>
    suspend fun delete(id: String): AppResult<Unit>
    suspend fun syncFromRemote(): AppResult<Int>
}
