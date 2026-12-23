package software.henrik.template.domain.model

import java.time.Instant

data class Note(
    val id: String,
    val title: String,
    val body: String,
    val updatedAt: Instant,
)
