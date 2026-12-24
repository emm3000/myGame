package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.feature.learning.reviews.sentence.homeComparison
import com.emm.mygame.feature.learning.reviews.sentence.homeSentence
import com.emm.mygame.feature.learning.reviews.sitting.EndPorts
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h400dp")
class ReviewCutScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    @Test
    fun `sends the word typed after a cut hint with check`() {
        openOn(homeRecall)
        cutAHint()
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("home")

        tapCheck()

        assertEquals(listOf("home"), learning.answers.map(FakeLearningRepository.AnswerRequest::answer))
    }

    @Test
    fun `sends the word typed after a cut hint with the keyboard's done`() {
        openOn(homeRecall)
        cutAHint()
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("home")

        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.waitForIdle()

        assertEquals(listOf("home"), learning.answers.map(FakeLearningRepository.AnswerRequest::answer))
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `brings the line of a cut check into view at the largest font scale`() {
        openOn(homeRecall)
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("home")
        learning.answerReview(ReviewAnswerResult.Unreachable)

        tapCheck()

        composeRule.assertWhollyInView(CUT_LINE)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `brings the line of a cut grade into view at the largest font scale`() {
        openOn(homeSentence.copy(comparison = homeComparison))
        learning.answerReview(ReviewAnswerResult.Unreachable)

        composeRule.waitPastADoubleTap()
        composeRule.onNodeWithText("Tenía la palabra").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.assertWhollyInView(CUT_LINE)
    }

    @Test
    fun `brings the line of a cut answer sent with the keyboard's done into view`() {
        openOn(homeRecall)
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput("home")
        learning.answerReview(ReviewAnswerResult.Unreachable)

        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.waitForIdle()

        composeRule.assertWhollyInView(CUT_LINE)
    }

    private fun openOn(due: DueReview) {
        learning.answerRead(dueNow(due))
        val viewModel =
            ReviewViewModel(
                DealtReviews.AllDue,
                learning,
                EndPorts(FakeLearnerRepository(), FakeLearnerWordsRepository(), FakeFinishedTalks()),
                FakePhoneVoice(canSpeak = true),
                FirstReadClock,
                zone = { ZoneOffset.UTC },
            )
        composeRule.setContent {
            MyGameTheme { ReviewRoute(dealt = DealtReviews.AllDue, navigation = nowhere, viewModel = viewModel) }
        }
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(due.gloss())).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun DueReview.gloss(): String = when (this) {
        is DueReview.Recognition -> word
        is DueReview.Recall -> gloss
        is DueReview.Sentence -> gloss
    }

    private fun cutAHint() {
        learning.answerHint(ReviewHintResult.Unreachable)
        composeRule.onNodeWithText("Pedir una pista").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(CUT_LINE).assertExists()
    }

    private fun tapCheck() {
        composeRule.onNode(wayOn("Comprobar")).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private object FirstReadClock : Clock {
        override fun now(): Instant = firstReadAt
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
    }
}
