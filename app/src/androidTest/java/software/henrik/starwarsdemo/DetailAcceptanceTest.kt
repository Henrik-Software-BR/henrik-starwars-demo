package software.henrik.starwarsdemo

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.Film
import software.henrik.starwarsdemo.domain.model.FilmDetail
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.PersonDetail
import software.henrik.starwarsdemo.domain.model.Planet
import software.henrik.starwarsdemo.domain.model.PlanetDetail
import software.henrik.starwarsdemo.domain.model.RelatedEntity
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.detail.FilmDetailScreen
import software.henrik.starwarsdemo.presentation.detail.PersonDetailScreen
import software.henrik.starwarsdemo.presentation.detail.PlanetDetailScreen

@RunWith(AndroidJUnit4::class)
class DetailAcceptanceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun personDetailNormalizesUnknownMassAndKeepsMainContentWhenRelationIsUnavailable() {
        composeRule.setContent {
            PersonDetailScreen(
                detail = PersonDetail(
                    person = person(massKg = null),
                    homeworld = RelatedEntity.Unavailable(ResourceId(ResourceType.PLANETS, 1)),
                    films = emptyList(),
                ),
                onBack = {},
            )
        }

        composeRule.onNodeWithTag("person_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onAllNodesWithTag("detail_field_height").assertCountEquals(1)
        composeRule.onNodeWithTag("detail_field_mass").assertIsDisplayed()
        composeRule.onAllNodesWithTag("detail_field_birth_year").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_gender").assertCountEquals(1)
        composeRule.onNodeWithTag("detail_field_mass_value").assertTextEquals("Não informado")
        composeRule.onAllNodesWithText("unknown").assertCountEquals(0)
        composeRule.onNodeWithTag("detail_relation_unavailable").assertIsDisplayed()
    }

    @Test
    fun availableRelatedEntitiesAreDisplayed() {
        composeRule.setContent {
            PersonDetailScreen(
                detail = PersonDetail(
                    person = person(),
                    homeworld = RelatedEntity.Available(planet()),
                    films = listOf(RelatedEntity.Available(film())),
                ),
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
    }

    @Test
    fun filmDetailDisplaysItsModelFieldsAndResolvedRelations() {
        composeRule.setContent {
            FilmDetailScreen(
                detail = FilmDetail(
                    film = film(),
                    characters = listOf(RelatedEntity.Available(person())),
                    planets = listOf(RelatedEntity.Available(planet())),
                ),
                onBack = {},
            )
        }

        composeRule.onNodeWithTag("film_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
        composeRule.onAllNodesWithTag("detail_field_episode").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_opening_crawl").assertCountEquals(1)
        composeRule.onNodeWithText("George Lucas").assertIsDisplayed()
        composeRule.onAllNodesWithTag("detail_field_producer").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_release_date").assertCountEquals(1)
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
    }

    @Test
    fun planetDetailDisplaysItsModelFieldsAndResolvedRelations() {
        composeRule.setContent {
            PlanetDetailScreen(
                detail = PlanetDetail(
                    planet = planet(),
                    residents = listOf(RelatedEntity.Available(person())),
                    films = listOf(RelatedEntity.Available(film())),
                ),
                onBack = {},
            )
        }

        composeRule.onNodeWithTag("planet_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
        composeRule.onAllNodesWithTag("detail_field_rotation_period").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_orbital_period").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_diameter").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_climate").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_gravity").assertCountEquals(1)
        composeRule.onNodeWithText("Desert").assertIsDisplayed()
        composeRule.onAllNodesWithTag("detail_field_surface_water").assertCountEquals(1)
        composeRule.onAllNodesWithTag("detail_field_population").assertCountEquals(1)
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
    }

    private fun person(
        massKg: Double? = 77.0,
    ) = Person(
        id = ResourceId(ResourceType.PEOPLE, 1),
        name = "Luke Skywalker",
        heightCm = 172,
        massKg = massKg,
        birthYear = "19BBY",
        gender = "male",
        homeworldId = ResourceId(ResourceType.PLANETS, 1),
        filmIds = listOf(ResourceId(ResourceType.FILMS, 1)),
    )

    private fun film() = Film(
        id = ResourceId(ResourceType.FILMS, 1),
        title = "A New Hope",
        episodeId = 4,
        openingCrawl = "It is a period of civil war.",
        director = "George Lucas",
        producer = "Gary Kurtz, Rick McCallum",
        releaseDate = "1977-05-25",
        characterIds = listOf(ResourceId(ResourceType.PEOPLE, 1)),
        planetIds = listOf(ResourceId(ResourceType.PLANETS, 1)),
    )

    private fun planet() = Planet(
        id = ResourceId(ResourceType.PLANETS, 1),
        name = "Tatooine",
        rotationPeriodHours = 23,
        orbitalPeriodDays = 304,
        diameterKm = 10465,
        climate = "arid",
        gravity = "1 standard",
        terrain = "Desert",
        surfaceWaterPercent = 1.0,
        population = 200000L,
        residentIds = listOf(ResourceId(ResourceType.PEOPLE, 1)),
        filmIds = listOf(ResourceId(ResourceType.FILMS, 1)),
    )
}