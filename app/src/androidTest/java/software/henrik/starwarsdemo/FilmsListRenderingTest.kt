package software.henrik.starwarsdemo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.Film
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.list.FilmsListScreen
import software.henrik.starwarsdemo.presentation.list.ResourceListUiState

@RunWith(AndroidJUnit4::class)
class FilmsListRenderingTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersPersistedFilmTitleAndSubtitle() {
        composeRule.setContent {
            FilmsListScreen(
                state = ResourceListUiState.Content(
                    items = listOf(
                        Film(
                            id = ResourceId(ResourceType.FILMS, 1),
                            title = "A New Hope",
                            episodeId = 4,
                            openingCrawl = null,
                            director = "George Lucas",
                            producer = null,
                            releaseDate = "1977-05-25",
                            characterIds = emptyList(),
                            planetIds = emptyList(),
                        ),
                    ),
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithTag("films_list").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
        composeRule.onNodeWithText("Episódio 4 · Direção: George Lucas · 1977").assertIsDisplayed()
    }
}