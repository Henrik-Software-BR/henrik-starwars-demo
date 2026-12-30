package software.henrik.starwarsdemo.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SwapiEnvelope<T>(
    val count: Int? = null,
    val next: String? = null,
    val previous: String? = null,
    val results: List<T> = emptyList(),
)

@Serializable
data class SwapiPersonDto(
    val name: String? = null,
    val height: String? = null,
    val mass: String? = null,
    @SerialName("birth_year") val birthYear: String? = null,
    val gender: String? = null,
    val homeworld: String? = null,
    val films: List<String> = emptyList(),
    val url: String? = null,
)

@Serializable
data class SwapiFilmDto(
    val title: String? = null,
    @SerialName("episode_id") val episodeId: Int? = null,
    @SerialName("opening_crawl") val openingCrawl: String? = null,
    val director: String? = null,
    val producer: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val characters: List<String> = emptyList(),
    val planets: List<String> = emptyList(),
    val url: String? = null,
)

@Serializable
data class SwapiPlanetDto(
    val name: String? = null,
    @SerialName("rotation_period") val rotationPeriod: String? = null,
    @SerialName("orbital_period") val orbitalPeriod: String? = null,
    val diameter: String? = null,
    val climate: String? = null,
    val gravity: String? = null,
    val terrain: String? = null,
    @SerialName("surface_water") val surfaceWater: String? = null,
    val population: String? = null,
    val residents: List<String> = emptyList(),
    val films: List<String> = emptyList(),
    val url: String? = null,
)