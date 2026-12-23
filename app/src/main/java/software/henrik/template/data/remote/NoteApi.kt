package software.henrik.template.data.remote

import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import software.henrik.template.data.remote.dto.NoteDto

interface NoteApi {
    @GET("notes")
    suspend fun list(): List<NoteDto>

    @PUT("notes/{id}")
    suspend fun upsert(@Path("id") id: String, body: NoteDto): NoteDto
}
