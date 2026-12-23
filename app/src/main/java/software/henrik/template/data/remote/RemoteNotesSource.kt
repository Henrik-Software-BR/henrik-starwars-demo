package software.henrik.template.data.remote

import software.henrik.template.core.result.AppError
import software.henrik.template.core.result.AppResult
import software.henrik.template.data.mapper.NoteMapper
import software.henrik.template.domain.model.Note

interface RemoteNotesSource {
    suspend fun pull(): AppResult<List<Note>>
    suspend fun push(note: Note): AppResult<Unit>
}

class RemoteNotesSourceImpl(
    private val api: NoteApi,
    private val mapper: NoteMapper,
) : RemoteNotesSource {
    override suspend fun pull(): AppResult<List<Note>> = runCatching {
        api.list().map(mapper::toDomain)
    }.fold(
        onSuccess = { AppResult.Success(it) },
        onFailure = { AppResult.Failure(AppError.Network(retryable = true)) },
    )

    override suspend fun push(note: Note): AppResult<Unit> = runCatching {
        api.upsert(note.id, mapper.toDto(note))
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Failure(AppError.Network(retryable = true)) },
    )
}

class RemoteNotesSourceDisabled : RemoteNotesSource {
    override suspend fun pull(): AppResult<List<Note>> = AppResult.Failure(AppError.RemoteDisabled)
    override suspend fun push(note: Note): AppResult<Unit> = AppResult.Failure(AppError.RemoteDisabled)
}
