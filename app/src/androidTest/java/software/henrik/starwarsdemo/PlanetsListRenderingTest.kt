package software.henrik.starwarsdemo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.Planet
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.list.ResourceListUiState
import software.henrik.starwarsdemo.presentation.list.PlanetsListScreen

@RunWith(AndroidJUnit4::class)
class PlanetsListRenderingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersPersistedPlanetNameAndSubtitle() {
        composeRule.setContent {
            PlanetsListScreen(
                state = ResourceListUiState.Content(
                    items = listOf(
                        Planet(
                            id = ResourceId(ResourceType.PLANETS, 1),
                            name = "Tatooine",
                            rotationPeriodHours = 23,
                            orbitalPeriodDays = 304,
                            diameterKm = 10465,
                            climate = "arid",
                            gravity = "1 standard",
                            terrain = "desert",
                            surfaceWaterPercent = 1.0,
                            population = 200000L,
                            residentIds = emptyList(),
                            filmIds = emptyList(),
                        ),
                    ),
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithTag("planets_list").assertIsDisplayed()
        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
        composeRule.onNodeWithText("Clima: arid · Terreno: desert · População: 200.000").assertIsDisplayed()
    }
}