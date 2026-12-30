package software.henrik.starwarsdemo.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import software.henrik.starwarsdemo.data.remote.dto.SwapiEnvelope
import software.henrik.starwarsdemo.data.remote.dto.SwapiFilmDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPersonDto
import software.henrik.starwarsdemo.data.remote.dto.SwapiPlanetDto

interface SwapiApi {
    @GET("people/")
    suspend fun people(
        @Query("page") page: Int? = null,
        @Query("search") search: String? = null,
    ): SwapiEnvelope<SwapiPersonDto>

    @GET("people/{id}/")
    suspend fun person(@Path("id") id: Int): SwapiPersonDto

    @GET("films/")
    suspend fun films(
        @Query("page") page: Int? = null,
        @Query("search") search: String? = null,
    ): SwapiEnvelope<SwapiFilmDto>

    @GET("films/{id}/")
    suspend fun film(@Path("id") id: Int): SwapiFilmDto

    @GET("planets/")
    suspend fun planets(
        @Query("page") page: Int? = null,
        @Query("search") search: String? = null,
    ): SwapiEnvelope<SwapiPlanetDto>

    @GET("planets/{id}/")
    suspend fun planet(@Path("id") id: Int): SwapiPlanetDto
}