package software.henrik.starwarsdemo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import software.henrik.starwarsdemo.domain.model.Person
import software.henrik.starwarsdemo.domain.model.ResourceId
import software.henrik.starwarsdemo.domain.model.ResourceType
import software.henrik.starwarsdemo.presentation.list.PeopleListScreen
import software.henrik.starwarsdemo.presentation.list.ResourceListUiState

@RunWith(AndroidJUnit4::class)
class ProcessRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun offlinePeopleListRestoresScrollPositionAndCachedContent() {
        val restorationTester = StateRestorationTester(composeRule)
        val people = (1..20).map { person(it, "Pessoa $it") }

        restorationTester.setContent {
            PeopleListScreen(
                state = ResourceListUiState.Content(
                    items = people,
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

        composeRule.onNodeWithTag("people_list").performScrollToIndex(12)
        composeRule.onNodeWithText("Pessoa 13").assertIsDisplayed()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithTag("offline_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("stale_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Pessoa 13").assertIsDisplayed()
    }

    private fun person(id: Int, name: String) = Person(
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