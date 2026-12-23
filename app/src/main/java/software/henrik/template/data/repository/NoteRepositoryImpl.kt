package software.henrik.template.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import software.henrik.template.core.dispatchers.AppDispatchers
import software.henrik.template.core.result.AppError
import software.henrik.template.core.result.AppResult
import software.henrik.template.data.local.db.NoteDao
import software.henrik.template.data.mapper.NoteMapper
import software.henrik.template.data.remote.RemoteNotesSource
import software.henrik.template.domain.model.Note
import software.henrik.template.domain.repository.NoteRepository
import javax.inject.Inject

class NoteRepositoryImpl @Inject constructor(
    private val dao: NoteDao,
    private val remote: RemoteNotesSource,
    private val mapper: NoteMapper,
    private val dispatchers: AppDispatchers,
) : NoteRepository {

    override fun observeNotes(): Flow<List<Note>> =
        dao.observeAll().map { list -> list.map(mapper::toDomain) }

    override suspend fun getById(id: String): AppResult<Note> =
        dao.getById(id)?.let { AppResult.Success(mapper.toDomain(it)) }
            ?: AppResult.Failure(AppError.NotFound(id))

    override suspend fun save(note: Note): AppResult<Unit> = runCatching {
        dao.upsert(mapper.toEntity(note))
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Failure(AppError.Storage(it)) },
    )

    override suspend fun delete(id: String): AppResult<Unit> = runCatching {
        dao.delete(id)
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Failure(AppError.Storage(it)) },
    )

    override suspend fun syncFromRemote(): AppResult<Int> = when (val result = remote.pull()) {
        is AppResult.Failure -> result
        is AppResult.Success -> runCatching {
            val now = System.currentTimeMillis()
            dao.upsertAll(result.value.map { mapper.toEntity(it, syncedAt = now) })
            result.value.size
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Failure(AppError.Storage(it)) },
        )
    }
}
