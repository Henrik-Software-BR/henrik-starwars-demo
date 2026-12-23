package software.henrik.template.data.mapper

import software.henrik.template.data.local.db.NoteEntity
import software.henrik.template.data.remote.dto.NoteDto
import software.henrik.template.domain.model.Note
import java.time.Instant
import javax.inject.Inject

class NoteMapper @Inject constructor() {
    fun toDomain(entity: NoteEntity) = Note(
        id = entity.id,
        title = entity.title,
        body = entity.body,
        updatedAt = Instant.ofEpochMilli(entity.updatedAt),
    )

    fun toEntity(note: Note, syncedAt: Long? = null) = NoteEntity(
        id = note.id,
        title = note.title,
        body = note.body,
        updatedAt = note.updatedAt.toEpochMilli(),
        syncedAt = syncedAt,
    )

    fun toDomain(dto: NoteDto) = Note(
        id = dto.id,
        title = dto.title,
        body = dto.body,
        updatedAt = Instant.ofEpochMilli(dto.updatedAt),
    )

    fun toDto(note: Note) = NoteDto(
        id = note.id,
        title = note.title,
        body = note.body,
        updatedAt = note.updatedAt.toEpochMilli(),
    )
}
