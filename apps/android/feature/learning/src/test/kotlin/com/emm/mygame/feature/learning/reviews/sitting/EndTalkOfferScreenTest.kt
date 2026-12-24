package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.nowhere
import com.emm.mygame.feature.learning.reviews.wayOn
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class EndTalkOfferScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sent: MutableList<ReviewIntent> = mutableListOf()

    private val talkLink: SemanticsMatcher = hasText("Habla de tu trabajo") and hasClickAction()

    private val goHome: SemanticsMatcher = hasText("Ir a Inicio") and hasClickAction()

    private val startReviews: SemanticsMatcher = wayOn("Empezar los repasos")

    private val besideStudy: ReviewUiState.NothingDue = ReviewUiState.NothingDue(
        dueAt = firstReadAt + 9.minutes,
        isReviewDue = false,
        sitting = endWithNoneMissed(wordCount = 3),
        wayOn = ReviewUiState.EndWayOn.StudyLesson(
            lesson = LessonId("lesson-12"),
            number = 12,
            start = ReviewUiState.LessonStart.Idle,
        ),
        isTalkOffered = true,
    )

    private fun draw(
        opening: ReviewUiState.NothingDue,
        dealt: DealtReviews = DealtReviews.AllDue,
        language: CopyLanguage? = null,
    ): MutableState<ReviewUiState.NothingDue> {
        val end: MutableState<ReviewUiState.NothingDue> = mutableStateOf(opening)
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    ReviewScreen(state = end.value, onIntent = sent::add, navigation = nowhere, dealt = dealt)
                }
            }
        }
        return end
    }

    private fun boundsOf(button: SemanticsMatcher): Rect {
        val drawn: SemanticsNode = composeRule.onNode(button).fetchSemanticsNode()
        return Rect(offset = drawn.positionInRoot, size = drawn.size.toSize())
    }

    private fun labelsFromTheTop(): List<String> = composeRule
        .onAllNodes(hasClickAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
        .fetchSemanticsNodes()
        .sortedBy { node: SemanticsNode -> node.positionInRoot.y }
        .map { node: SemanticsNode ->
            node.config[SemanticsProperties.Text].joinToString(" ")
        }

    @Test
    fun `the talk is the last link, under the lesson to study and Go home`() {
        draw(besideStudy)

        assertEquals(listOf("Estudiar la lección 12", "Ir a Inicio", "Habla de tu trabajo"), labelsFromTheTop())
    }

    @Test
    fun `the talk is the last link under Go home alone`() {
        draw(besideStudy.copy(wayOn = ReviewUiState.EndWayOn.Home))

        assertEquals(listOf("Ir a Inicio", "Habla de tu trabajo"), labelsFromTheTop())
    }

    @Test
    fun `the talk is the last link at the end of a lesson's own reviews`() {
        draw(besideStudy, dealt = DealtReviews.OfLesson(LessonId("lesson-1")))

        assertEquals("Habla de tu trabajo", labelsFromTheTop().last())
    }

    @Test
    fun `an end that offers no talk draws no link to one`() {
        draw(besideStudy.copy(isTalkOffered = false))

        composeRule.onNode(talkLink).assertDoesNotExist()
    }

    @Test
    fun `a tap on the link asks for the talk`() {
        draw(besideStudy)

        composeRule.onNode(talkLink).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.TalkTapped), sent)
    }

    @Test
    fun `Start the reviews is drawn where the link stood once a word is due`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(besideStudy)
        val linkWhileNoneIsDue: Rect = boundsOf(talkLink)

        composeRule.runOnIdle { end.value = besideStudy.copy(isReviewDue = true, isTalkOffered = false) }
        composeRule.waitForIdle()

        composeRule.onNode(talkLink).assertDoesNotExist()
        assertEquals(linkWhileNoneIsDue.top, boundsOf(startReviews).top)
    }

    @Test
    fun `Go home does not move when the learner read brings the link`() {
        val end: MutableState<ReviewUiState.NothingDue> = draw(besideStudy.copy(isTalkOffered = false))
        val beforeTheLink: Rect = boundsOf(goHome)

        composeRule.runOnIdle { end.value = besideStudy }
        composeRule.waitForIdle()

        composeRule.onNode(talkLink).assertExists()
        assertEquals(beforeTheLink, boundsOf(goHome))
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the link can be reached whole on a 360 by 640 window at font scale 2`() {
        draw(besideStudy, language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both))

        composeRule.onNode(talkLink).performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }
}
