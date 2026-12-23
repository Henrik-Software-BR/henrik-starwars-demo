package software.henrik.template.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NoteDto(
    val id: String,
    val title: String,
    val body: String,
    @SerialName("updated_at") val updatedAt: Long,
)
