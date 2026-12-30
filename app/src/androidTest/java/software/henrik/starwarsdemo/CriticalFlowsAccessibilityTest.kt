package software.henrik.starwarsdemo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.favorite.FavoriteViewModelState
import software.henrik.starwarsdemo.presentation.favorite.FavoritesScreen
import software.henrik.starwarsdemo.presentation.list.PeopleListScreen
import software.henrik.starwarsdemo.presentation.list.ResourceListUiState

@RunWith(AndroidJUnit4::class)
class CriticalFlowsAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun offlinePeopleListExposesTaggedAndLabeledRefreshControl() {
        composeRule.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Content(
                    items = listOf(person()),
                    isOffline = true,
                    isStale = true,
                    lastSyncedAt = "30/12/2026 15:45",
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithTag("people_list").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("stale_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("people_refresh").assertHasClickAction()
        composeRule.onNodeWithText("Atualizar").assertHasClickAction()
        composeRule.onNodeWithTag("favorite_people:1", useUnmergedTree = true)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun peopleFavoriteControlTogglesWithoutOpeningDetail() {
        val favoriteId = ResourceId(ResourceType.PEOPLE, 1)
        var openedDetail = false
        var toggledId: ResourceId? = null
        composeRule.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Content(items = listOf(person())),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
                onItemClick = { openedDetail = true },
                onFavoriteClick = { toggledId = it },
            )
        }

        composeRule.onNodeWithTag("favorite_people:1")
            .assertHasClickAction()
            .performClick()

        composeRule.onNodeWithTag("resource_avatar_people:1", useUnmergedTree = true)
            .assertTextEquals("LS")

        composeRule.runOnIdle {
            assertFalse(openedDetail)
            assertTrue(toggledId == favoriteId)
        }
    }

    @Test
    fun favoriteControlsExposeTalkBackDescriptionsAndTestTags() {
        val favoriteId = ResourceId(ResourceType.PEOPLE, 1)
        var openedId: ResourceId? = null
        composeRule.setContent {
            FavoritesScreen(
                state = FavoriteViewModelState.Content(
                    groups = mapOf(
                        ResourceType.PEOPLE to listOf(favoriteId),
                        ResourceType.FILMS to emptyList(),
                        ResourceType.PLANETS to emptyList(),
                    ),
                    pendingIds = emptySet(),
                    labels = mapOf(favoriteId to "Luke Skywalker"),
                ),
                onOpenDetail = { openedId = it },
                onRemoveFavorite = {},
            )
        }

        composeRule.onNodeWithTag("favorites_section_people").assertIsDisplayed()
        composeRule.onNodeWithTag("favorite_item_people_1").assertHasClickAction().performClick()
        composeRule.onNodeWithContentDescription("Abrir detalhe de Luke Skywalker").assertHasClickAction()
        composeRule.onNodeWithTag("favorite_remove_people_1").assertHasClickAction()
        composeRule.onNodeWithContentDescription("Remover Luke Skywalker dos favoritos").assertIsDisplayed()
        composeRule.runOnIdle { assertTrue(openedId == favoriteId) }
    }

    @Test
    fun peopleTextRespectsAnIncreasedFontScale() {
        val fontScale = mutableStateOf(1f)

        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.value)) {
                PeopleListScreen(
                    state = ResourceListUiState.Content(items = listOf(person())),
                    onRefresh = {},
                    onLoadNextPage = {},
                    onRetry = {},
                    onSearchQueryChange = {},
                )
            }
        }

        val normalBounds = composeRule.onNodeWithText("Luke Skywalker").getUnclippedBoundsInRoot()
        composeRule.runOnUiThread { fontScale.value = 2f }
        composeRule.waitForIdle()
        val enlargedBounds = composeRule.onNodeWithText("Luke Skywalker").getUnclippedBoundsInRoot()

        assertTrue(enlargedBounds.bottom - enlargedBounds.top > normalBounds.bottom - normalBounds.top)
    }

    private fun person() = Person(
        id = ResourceId(ResourceType.PEOPLE, 1),
        name = "Luke Skywalker",
        heightCm = 172,
        massKg = 77.0,
        birthYear = "19BBY",
        gender = "male",
        homeworldId = null,
        filmIds = emptyList(),
    )
}