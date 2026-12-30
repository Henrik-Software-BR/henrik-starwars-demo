package software.henrik.starwarsdemo

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.favorite.FavoriteViewModelState
import software.henrik.starwarsdemo.presentation.favorite.FavoritesScreen

@RunWith(AndroidJUnit4::class)
class FavoritesAcceptanceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateHasAccessibleProgressIndicator() {
        composeRule.setContent {
            FavoritesScreen(
                state = FavoriteViewModelState.Loading(),
                onOpenDetail = {},
                onRemoveFavorite = {},
            )
        }

        composeRule.onNodeWithTag("favorites_loading").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Carregando favoritos").assertIsDisplayed()
    }

    @Test
    fun emptyFavoritesShowLocalizedEmptyState() {
        composeRule.setContent {
            FavoritesScreen(
                state = contentState(),
                onOpenDetail = {},
                onRemoveFavorite = {},
            )
        }

        composeRule.onNodeWithTag("favorites_empty").assertIsDisplayed()
        composeRule.onNodeWithText("Você ainda não tem favoritos.").assertIsDisplayed()
    }

    @Test
    fun mixedFavoritesAreGroupedAndNewestAppearsFirstWithinItsGroup() {
        val latestPerson = ResourceId(ResourceType.PEOPLE, 2)
        val oldestPerson = ResourceId(ResourceType.PEOPLE, 1)
        composeRule.setContent {
            FavoritesScreen(
                state = contentState(
                    people = listOf(latestPerson, oldestPerson),
                    films = listOf(ResourceId(ResourceType.FILMS, 4)),
                    planets = listOf(ResourceId(ResourceType.PLANETS, 7)),
                    labels = mapOf(
                        latestPerson to "Leia Organa",
                        oldestPerson to "Luke Skywalker",
                        ResourceId(ResourceType.FILMS, 4) to "A New Hope",
                        ResourceId(ResourceType.PLANETS, 7) to "Alderaan",
                    ),
                ),
                onOpenDetail = {},
                onRemoveFavorite = {},
            )
        }

        composeRule.onNodeWithTag("favorites_section_people").assertIsDisplayed()
        composeRule.onNodeWithTag("favorites_section_films").assertIsDisplayed()
        composeRule.onNodeWithTag("favorites_section_planets").assertIsDisplayed()
        composeRule.onNodeWithText("Leia Organa").assertIsDisplayed()
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
        composeRule.onNodeWithText("Alderaan").assertIsDisplayed()

        val latestBounds = composeRule.onNodeWithTag("favorite_item_people_2").getUnclippedBoundsInRoot()
        val oldestBounds = composeRule.onNodeWithTag("favorite_item_people_1").getUnclippedBoundsInRoot()
        assertTrue(latestBounds.top < oldestBounds.top)
    }

    @Test
    fun missingLocalLabelFallsBackToTypedIdAndStillOpensItsDetail() {
        val missingId = ResourceId(ResourceType.PEOPLE, 404)
        var openedId: ResourceId? = null
        composeRule.setContent {
            FavoritesScreen(
                state = contentState(people = listOf(missingId)),
                onOpenDetail = { openedId = it },
                onRemoveFavorite = {},
            )
        }

        composeRule.onNodeWithText("people:404").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Abrir detalhe de people:404").assertHasClickAction()
        composeRule.onNodeWithTag("favorite_item_people_404").assertHasClickAction().performClick()
        composeRule.runOnIdle { assertEquals(missingId, openedId) }
    }

    @Test
    fun removeControlIsAccessibleAndDisabledWhileFavoriteWriteIsPending() {
        val id = ResourceId(ResourceType.PEOPLE, 2)
        composeRule.setContent {
            FavoritesScreen(
                state = contentState(
                    people = listOf(id),
                    pendingIds = setOf(id),
                    labels = mapOf(id to "Leia Organa"),
                ),
                onOpenDetail = {},
                onRemoveFavorite = {},
            )
        }

        composeRule.onNodeWithContentDescription("Remover Leia Organa dos favoritos").assertIsDisplayed()
        composeRule.onNodeWithTag("favorite_remove_people_2").assertIsNotEnabled()
    }

    private fun contentState(
        people: List<ResourceId> = emptyList(),
        films: List<ResourceId> = emptyList(),
        planets: List<ResourceId> = emptyList(),
        pendingIds: Set<ResourceId> = emptySet(),
        labels: Map<ResourceId, String?> = emptyMap(),
    ) = FavoriteViewModelState.Content(
        groups = mapOf(
            ResourceType.PEOPLE to people,
            ResourceType.FILMS to films,
            ResourceType.PLANETS to planets,
        ),
        pendingIds = pendingIds,
        labels = labels,
    )
}