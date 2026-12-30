package software.henrik.starwarsdemo.data.mapper

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType

class SwapiMapperTest {
    private val mapper = SwapiMapper()

    @Test
    fun `person maps numeric values and typed relations`() {
        val person = mapper.mapPerson(
            id = 1,
            name = "Luke Skywalker",
            height = "172",
            mass = "unknown",
            birthYear = "19BBY",
            gender = "male",
            homeworld = "https://swapi.dev/api/planets/1/",
            films = listOf("https://swapi.dev/api/films/1/"),
        )

        assertEquals(ResourceId(ResourceType.PEOPLE, 1), person.id)
        assertEquals("people:1", person.id.localId)
        assertEquals(172, person.heightCm)
        assertNull(person.massKg)
        assertEquals(ResourceId(ResourceType.PLANETS, 1), person.homeworldId)
        assertEquals(listOf(ResourceId(ResourceType.FILMS, 1)), person.filmIds)
    }

    @Test
    fun `person unknown name is normalized without throwing`() {
        val person = mapper.mapPerson(
            id = 1,
            name = "unknown",
            height = null,
            mass = null,
            birthYear = null,
            gender = null,
            homeworld = null,
            films = emptyList(),
        )

        assertNull(person.name)
    }

    @Test
    fun `film relations use resource-specific identifiers`() {
        val film = mapper.mapFilm(
            id = 1,
            title = "A New Hope",
            episodeId = 4,
            openingCrawl = "A long time ago...",
            director = "George Lucas",
            producer = "Gary Kurtz",
            releaseDate = "1977-05-25",
            characters = listOf("https://swapi.dev/api/people/1"),
            planets = listOf("https://swapi.dev/api/planets/1/"),
        )

        assertEquals(ResourceId(ResourceType.FILMS, 1), film.id)
        assertEquals(listOf(ResourceId(ResourceType.PEOPLE, 1)), film.characterIds)
        assertEquals(listOf(ResourceId(ResourceType.PLANETS, 1)), film.planetIds)
    }

    @Test
    fun `planet invalid numeric fields and unavailable text become null`() {
        val planet = mapper.mapPlanet(
            id = 1,
            name = "Tatooine",
            rotationPeriod = "unknown",
            orbitalPeriod = "304",
            diameter = "not-a-number",
            climate = "arid",
            gravity = "1 standard",
            terrain = "desert",
            surfaceWater = "1",
            population = "200000",
            residents = emptyList(),
            films = emptyList(),
        )

        assertEquals(ResourceId(ResourceType.PLANETS, 1), planet.id)
        assertNull(planet.rotationPeriodHours)
        assertNull(planet.diameterKm)
        assertEquals(304, planet.orbitalPeriodDays)
        assertEquals(1.0, planet.surfaceWaterPercent)
        assertEquals(200000L, planet.population)
    }
}