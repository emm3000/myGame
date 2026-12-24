package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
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
import com.emm.mygame.core.model.learning.ReviewsReadResult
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

    @Test
    fun `a recall that comes back after a cut answer says that this may be the last try`() {
        openOn(homeRecall)
        cutAnAnswer("home")

        tapCheck()
        comeBack(homeRecall)

        composeRule.onNodeWithText(RECALL_IN_DOUBT).assertExists()
    }

    @Test
    fun `the line is still drawn when the reviews are read only at a second try`() {
        openOn(homeRecall)
        cutAnAnswer("home")
        tapCheck()
        learning.answerRead(ReviewsReadResult.Unreachable)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText("Volver a intentarlo")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Volver a intentarlo").performClick()
        comeBack(homeRecall)

        composeRule.onNodeWithText(RECALL_IN_DOUBT).assertExists()
    }

    @Test
    fun `a recognition that comes back after a cut answer says to choose again`() {
        openOn(schoolRecognition)
        composeRule.onNodeWithText("escuela").performScrollTo().performClick()
        learning.answerReview(ReviewAnswerResult.Unreachable)
        tapCheck()

        tapCheck()
        comeBack(schoolRecognition)

        composeRule.onNodeWithText("No sabemos si tu respuesta llegó. Elige otra vez.").assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the line of a recall that comes back is in view at the largest font scale`() {
        openOn(homeRecall)
        cutAnAnswer("home")

        tapCheck()
        comeBack(homeRecall)

        composeRule.assertWhollyInView(RECALL_IN_DOUBT)
    }

    @Test
    fun `TalkBack announces the line of a recall that comes back`() {
        openOn(homeRecall)
        cutAnAnswer("home")

        tapCheck()
        comeBack(homeRecall)

        composeRule.onNodeWithText(RECALL_IN_DOUBT)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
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
        is DueReview.Recognition -> choices.first().gloss
        is DueReview.Recall -> gloss
        is DueReview.Sentence -> gloss
    }

    private fun cutAHint() {
        learning.answerHint(ReviewHintResult.Unreachable)
        composeRule.onNodeWithText("Pedir una pista").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(CUT_LINE).assertExists()
    }

    private fun cutAnAnswer(typed: String) {
        composeRule.onNode(hasSetTextAction()).performScrollTo().performTextInput(typed)
        learning.answerReview(ReviewAnswerResult.Unreachable)
        tapCheck()
    }

    private fun comeBack(due: DueReview) {
        learning.answerRead(dueNow(due))
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(due.gloss())).fetchSemanticsNodes().isNotEmpty()
        }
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

        const val RECALL_IN_DOUBT: String =
            "No sabemos si tu respuesta llegó. Escribe la palabra otra vez: este puede ser tu último intento."
    }
}
