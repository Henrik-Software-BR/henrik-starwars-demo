package software.henrik.starwarsdemo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun navigationTabsShowLocalizedLabelsInSpecifiedOrder() {
        val tabs = listOf(
            "people" to "Pessoas",
            "films" to "Filmes",
            "planets" to "Planetas",
            "favorites" to "Favoritos",
        )

        tabs.forEach { (_, label) ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }

        val labelBounds = tabs.map { (_, label) ->
            composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
        }

        assertTrue(labelBounds.zipWithNext().all { (left, right) -> left.right <= right.left })
    }

    @Test
    fun eachNavigationTabOpensItsDestination() {
        listOf("people", "films", "planets", "favorites").forEach { route ->
            composeRule.onNodeWithTag("tab_$route").performClick()
            composeRule.onNodeWithTag("screen_$route").assertIsDisplayed()
        }
    }

    @Test
    fun switchingTabsAndRecreatingActivityPreservesSelectedList() {
        composeRule.onNodeWithTag("screen_people").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_films").performClick()
        composeRule.onNodeWithTag("screen_films").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithTag("screen_films").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_films").assertIsSelected()
    }
}