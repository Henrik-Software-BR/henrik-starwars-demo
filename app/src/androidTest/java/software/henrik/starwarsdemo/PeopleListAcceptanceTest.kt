package software.henrik.starwarsdemo

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.list.ResourceListUiState
import software.henrik.starwarsdemo.presentation.list.PeopleListScreen

@RunWith(AndroidJUnit4::class)
class PeopleListAcceptanceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun firstOpenShowsLoadingBeforePersistedPeople() {
        val state = mutableStateOf<ResourceListUiState>(ResourceListUiState.Loading)

        composeRule.setContent {
            PeopleListScreen(
                state = state.value,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithTag("people_loading").assertIsDisplayed()

        composeRule.runOnUiThread {
            state.value = ResourceListUiState.Content(
                items = listOf(person()),
            )
        }
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithTag("people_list").assertIsDisplayed()
    }

    @Test
    fun offlineCachedPeopleShowsOfflineStaleAndLastSync() {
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

        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithTag("offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("stale_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Última atualização: 30/12/2026 15:45").assertIsDisplayed()
    }

    @Test
    fun offlineWithoutCacheShowsRetryableError() {
        var retries = 0
        composeRule.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Error(isOffline = true),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = { retries += 1 },
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithText("Não foi possível carregar a lista. Tente novamente.").assertIsDisplayed()
        composeRule.onNodeWithTag("people_retry").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun refreshActionIsAvailableForCachedPeople() {
        var refreshes = 0
        composeRule.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Content(
                    items = listOf(person()),
                    hasNextPage = true,
                ),
                onRefresh = { refreshes += 1 },
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithTag("people_refresh").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, refreshes) }
    }

    @Test
    fun persistedEmptyPageShowsEmptyState() {
        composeRule.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Empty(),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithText("Nenhum item de Pessoas encontrado.").assertIsDisplayed()
    }

    @Test
    fun scrollingToTheEndRequestsTheNextPage() {
        var pageRequests = 0
        composeRule.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Content(
                    items = (1..12).map { person(it, "Pessoa $it") },
                    hasNextPage = true,
                ),
                onRefresh = {},
                onLoadNextPage = { pageRequests += 1 },
                onRetry = {},
                onSearchQueryChange = {},
            )
        }

        composeRule.onNodeWithTag("people_list").performScrollToIndex(11)
        composeRule.runOnIdle { assertTrue(pageRequests > 0) }
    }

    private fun person(id: Int = 1, name: String = "Luke Skywalker") = Person(
        id = ResourceId(ResourceType.PEOPLE, id),
        name = name,
        heightCm = 172,
        massKg = 77.0,
        birthYear = "19BBY",
        gender = "male",
        homeworldId = null,
        filmIds = emptyList(),
    )
}