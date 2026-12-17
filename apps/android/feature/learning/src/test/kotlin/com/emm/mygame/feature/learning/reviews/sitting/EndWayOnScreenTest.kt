package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.control.OUTLINED_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewNavigation
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.wayOn
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class EndWayOnScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val ways: MutableList<String> = mutableListOf()

    private val sent: MutableList<ReviewIntent> = mutableListOf()

    private val navigation: ReviewNavigation = ReviewNavigation(
        onPracticeOpen = { words: List<WordId> -> ways += "practice of ${words.map(WordId::value)}" },
        onHomeOpen = { ways += "home" },
        onClose = { ways += "close" },
    )

    private val missed: List<WordId> = listOf(WordId("lesson-1-1"), WordId("lesson-2-1"))

    private val goHomeBelow: SemanticsMatcher = hasTestTag(OUTLINED_PILL) and hasText("Ir a Inicio")

    private fun draw(wayOn: ReviewUiState.EndWayOn) {
        val end = ReviewUiState.NothingDue(
            dueAt = firstReadAt + 9.minutes,
            isReviewDue = false,
            sitting = null,
            wayOn = wayOn,
        )
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = end, onIntent = sent::add, navigation = navigation) }
        }
    }

    @Test
    fun `the filled button opens the practice of the missed words`() {
        draw(ReviewUiState.EndWayOn.Practice(missed))

        composeRule.onNode(wayOn("Practicar estas palabras")).performScrollTo().performClick()

        assertEquals(listOf("practice of [lesson-1-1, lesson-2-1]"), ways)
    }

    @Test
    fun `Go home is a second button beside another way on`() {
        draw(ReviewUiState.EndWayOn.Practice(missed))

        composeRule.onNode(goHomeBelow).performScrollTo().performClick()

        assertEquals(listOf("home"), ways)
    }

    @Test
    fun `Go home is the one filled button when nothing else leads on`() {
        draw(ReviewUiState.EndWayOn.Home)

        composeRule.onNode(wayOn("Ir a Inicio")).assertExists()
        composeRule.onAllNodesWithTag(OUTLINED_PILL).assertCountEquals(0)
    }

    @Test
    fun `while the way on is read, Go home is already there and no filled button is`() {
        draw(ReviewUiState.EndWayOn.Reading)

        composeRule.onNode(goHomeBelow).assertExists()
        composeRule.onAllNodesWithTag(INK_PILL).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `both buttons can be reached on a 360 by 640 window at font scale 2`() {
        draw(ReviewUiState.EndWayOn.Practice(missed))

        composeRule.onNode(wayOn("Practicar estas palabras")).performScrollTo().assertIsDisplayed()
        composeRule.onNode(goHomeBelow).performScrollTo().assertIsDisplayed()
    }
}
