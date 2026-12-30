package software.henrik.starwarsdemo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.core.result.AppError
import software.henrik.starwarsdemo.domain.connectivity.ConnectivityState
import software.henrik.starwarsdemo.domain.model.Film
import software.henrik.starwarsdemo.domain.model.GlobalSearchResults
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.Planet
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.domain.model.SearchCategoryResult
import software.henrik.starwarsdemo.domain.model.SearchMatch
import software.henrik.starwarsdemo.presentation.list.FilmsListScreen
import software.henrik.starwarsdemo.presentation.list.PeopleListScreen
import software.henrik.starwarsdemo.presentation.list.PlanetsListScreen
import software.henrik.starwarsdemo.presentation.list.ResourceListUiState
import software.henrik.starwarsdemo.presentation.search.SearchViewModelState

@RunWith(AndroidJUnit4::class)
class GlobalSearchAcceptanceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun globalResultsAreGroupedAndSearchFieldIsAccessible() {
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = "luke",
                searchState = results(
                    people = listOf(person("Luke Skywalker")),
                    films = listOf(film("The Last Luke")),
                    planets = listOf(planet("Luke's planet")),
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithTag("global_search_input").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Buscar globalmente em Pessoas, Filmes e Planetas")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_category_people").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_category_films").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_category_planets").assertIsDisplayed()
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("The Last Luke").assertIsDisplayed()
        composeRule.onNodeWithText("Luke's planet").assertIsDisplayed()
        composeRule.onAllNodesWithText("Pessoa local").assertCountEquals(0)
    }

    @Test
    fun searchFieldForwardsTermToTheSharedSearchState() {
        var query by mutableStateOf("")
        var submittedQuery: String? = null
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = query,
                searchState = SearchViewModelState.Idle,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = { value ->
                    query = value
                    submittedQuery = value
                },
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithTag("global_search_input").performTextInput("luke")
        composeRule.runOnIdle { assertEquals("luke", submittedQuery) }
    }

    @Test
    fun allResourceListsExposeTheAccessibleGlobalSearchField() {
        var resourceType by mutableStateOf(ResourceType.PEOPLE)
        composeRule.setContent { ResourceListScreen(resourceType) }

        ResourceType.entries.forEach { type ->
            composeRule.runOnIdle { resourceType = type }
            composeRule.onNodeWithTag("global_search_input").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Buscar globalmente em Pessoas, Filmes e Planetas")
                .assertIsDisplayed()
        }
    }

    @Test
    fun partialFailureKeepsOtherCategoriesAndShowsStaleLocalMatches() {
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = "luke",
                searchState = results(
                    people = listOf(person("Luke Skywalker")),
                    films = listOf(film("A New Hope", isStale = true)),
                    planets = listOf(planet("Tatooine")),
                    filmFailure = AppError.Network(retryable = true),
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_stale_films").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_failure_films").assertIsDisplayed()
        composeRule.onAllNodesWithTag("global_search_failure_people").assertCountEquals(0)
    }

    @Test
    fun totalFailureKeepsStaleRoomMatchesAndMarksEveryCategoryUnavailable() {
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = "luke",
                searchState = results(
                    people = listOf(person("Luke Skywalker", isStale = true)),
                    films = listOf(film("A New Hope", isStale = true)),
                    planets = listOf(planet("Tatooine", isStale = true)),
                    peopleFailure = AppError.Network(retryable = true),
                    filmFailure = AppError.Network(retryable = true),
                    planetFailure = AppError.Network(retryable = true),
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("A New Hope").assertIsDisplayed()
        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
        ResourceType.entries.forEach { type ->
            composeRule.onNodeWithTag("global_search_stale_${type.path}").assertIsDisplayed()
            composeRule.onNodeWithTag("global_search_failure_${type.path}").assertIsDisplayed()
        }
    }

    @Test
    fun totalFailureWithoutLocalMatchesOffersRetry() {
        var retries = 0
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = "luke",
                searchState = SearchViewModelState.Error(
                    query = "luke",
                    error = AppError.Network(retryable = true),
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
                onRetrySearch = { retries++ },
            )
        }

        composeRule.onNodeWithTag("global_search_error").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_retry").assertIsDisplayed().performClick()
        composeRule.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun offlineSearchShowsRoomMatchesAcrossCategoriesAndOfflineStatus() {
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = "luke",
                searchState = results(
                    people = listOf(person("Luke Skywalker", isStale = true)),
                    planets = listOf(planet("Tatooine", isStale = true)),
                    connectivity = ConnectivityState.Offline,
                ),
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithTag("global_search_offline").assertIsDisplayed()
        composeRule.onNodeWithText("Luke Skywalker").assertIsDisplayed()
        composeRule.onNodeWithText("Tatooine").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_category_people").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_category_planets").assertIsDisplayed()
    }

    @Test
    fun noMatchesOfferClearAndClearingRestoresNormalList() {
        var query by mutableStateOf("luke")
        var searchState by mutableStateOf<SearchViewModelState>(results())
        var clearedQuery: String? = null
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = query,
                searchState = searchState,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = { value ->
                    query = value
                    clearedQuery = value
                    if (value.isEmpty()) searchState = SearchViewModelState.Idle
                },
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithTag("global_search_empty").assertIsDisplayed()
        composeRule.onNodeWithTag("global_search_clear").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Pessoa local").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals("", clearedQuery) }
    }

    @Test
    fun shorteningQueryRestoresLocalListWithoutStartingAnotherSearch() {
        var query by mutableStateOf("luke")
        var searchState by mutableStateOf<SearchViewModelState>(
            results(people = listOf(person("Luke Skywalker"))),
        )
        var remoteSearches = 0
        composeRule.setContent {
            PeopleListScreen(
                state = normalListState(),
                searchQuery = query,
                searchState = searchState,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = { value ->
                    query = value
                    if (value.length < 3) {
                        searchState = SearchViewModelState.Idle
                    } else {
                        remoteSearches++
                    }
                },
                onRetrySearch = {},
            )
        }

        composeRule.onNodeWithTag("global_search_input").performTextClearance()
        composeRule.onNodeWithTag("global_search_input").performTextInput("Lu")
        composeRule.onNodeWithText("Pessoa local").assertIsDisplayed()
        composeRule.onAllNodesWithText("Luke Skywalker").assertCountEquals(0)
        composeRule.runOnIdle { assertEquals(0, remoteSearches) }
    }

    private fun results(
        people: List<SearchMatch> = emptyList(),
        films: List<SearchMatch> = emptyList(),
        planets: List<SearchMatch> = emptyList(),
        peopleFailure: AppError? = null,
        filmFailure: AppError? = null,
        planetFailure: AppError? = null,
        connectivity: ConnectivityState = ConnectivityState.Online,
    ) = SearchViewModelState.Results(
        GlobalSearchResults(
            query = "luke",
            categories = mapOf(
                ResourceType.PEOPLE to SearchCategoryResult(people, peopleFailure),
                ResourceType.FILMS to SearchCategoryResult(films, filmFailure),
                ResourceType.PLANETS to SearchCategoryResult(planets, planetFailure),
            ),
            connectivity = connectivity,
        ),
    )

    private fun normalListState() = ResourceListUiState.Content(
        items = listOf(person("Pessoa local").resource),
    )

    @Composable
    private fun ResourceListScreen(resourceType: ResourceType) {
        when (resourceType) {
            ResourceType.PEOPLE -> PeopleListScreen(
                state = ResourceListUiState.Loading,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
            ResourceType.FILMS -> FilmsListScreen(
                state = ResourceListUiState.Loading,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
            ResourceType.PLANETS -> PlanetsListScreen(
                state = ResourceListUiState.Loading,
                onRefresh = {},
                onLoadNextPage = {},
                onRetry = {},
                onSearchQueryChange = {},
            )
        }
    }

    private fun person(name: String, isStale: Boolean = false) = SearchMatch(
        resource = Person(
            id = ResourceId(ResourceType.PEOPLE, 1),
            name = name,
            heightCm = null,
            massKg = null,
            birthYear = null,
            gender = null,
            homeworldId = null,
            filmIds = emptyList(),
        ),
        isStale = isStale,
    )

    private fun film(title: String, isStale: Boolean = false) = SearchMatch(
        resource = Film(
            id = ResourceId(ResourceType.FILMS, 2),
            title = title,
            episodeId = 4,
            openingCrawl = null,
            director = null,
            producer = null,
            releaseDate = null,
            characterIds = emptyList(),
            planetIds = emptyList(),
        ),
        isStale = isStale,
    )

    private fun planet(name: String, isStale: Boolean = false) = SearchMatch(
        resource = Planet(
            id = ResourceId(ResourceType.PLANETS, 3),
            name = name,
            rotationPeriodHours = null,
            orbitalPeriodDays = null,
            diameterKm = null,
            climate = null,
            gravity = null,
            terrain = null,
            surfaceWaterPercent = null,
            population = null,
            residentIds = emptyList(),
            filmIds = emptyList(),
        ),
        isStale = isStale,
    )
}