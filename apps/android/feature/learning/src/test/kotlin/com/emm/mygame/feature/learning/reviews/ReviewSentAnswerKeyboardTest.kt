package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.feature.learning.reviews.sentence.TYPED_SENTENCE
import com.emm.mygame.feature.learning.reviews.sentence.recallingSentence
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h891dp")
class ReviewSentAnswerKeyboardTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var openKeyboards: Int = 0

    private val countingKeyboards: PlatformTextInputInterceptor =
        PlatformTextInputInterceptor { request: PlatformTextInputMethodRequest, session: PlatformTextInputSession ->
            openKeyboards += 1
            try {
                session.startInputMethod(request)
            } finally {
                openKeyboards -= 1
            }
        }

    @Test
    fun `leaves the keyboard closed over a near-miss that comes back after the wait for a check is drawn`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("shcool"))
        tapField()

        tapCheck()
        answer(shown, ReviewUiState.ReviewStep.NearMiss)

        assertOpenKeyboards(0)
    }

    @Test
    fun `leaves the keyboard closed over a cut that comes back after the wait for a check is drawn`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("school"))
        tapField()

        tapCheck()
        answer(shown, ReviewUiState.ReviewStep.Unreachable)

        assertOpenKeyboards(0)
    }

    @Test
    fun `leaves the keyboard closed over a cut that comes back before the wait for a check is drawn`() {
        drawAnsweringAtOnce(recallTyped("school"), ReviewUiState.ReviewStep.Unreachable)
        tapField()

        tapCheck()

        assertOpenKeyboards(0)
    }

    @Test
    fun `leaves the keyboard closed over a cut that comes back before the wait for the done key is drawn`() {
        drawAnsweringAtOnce(recallTyped("school"), ReviewUiState.ReviewStep.Unreachable)
        tapField()

        composeRule.onNode(hasSetTextAction()).performImeAction()

        assertOpenKeyboards(0)
    }

    @Test
    fun `leaves the keyboard closed over a cut that comes back after the wait for the done key is drawn`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("school"))
        tapField()

        composeRule.onNode(hasSetTextAction()).performImeAction()
        answer(shown, ReviewUiState.ReviewStep.Unreachable)

        assertOpenKeyboards(0)
    }

    @Test
    fun `opens the next card with the keyboard closed after a check`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("school"))
        tapField()

        tapCheck()
        answer(shown, ReviewUiState.ReviewStep.Correct(retainedLesson = null))
        dealNextRecall(shown)

        assertOpenKeyboards(0)
    }

    @Test
    fun `opens the next card with the keyboard closed after the done key`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("school"))
        tapField()

        composeRule.onNode(hasSetTextAction()).performImeAction()
        answer(shown, ReviewUiState.ReviewStep.Correct(retainedLesson = null))
        dealNextRecall(shown)

        assertOpenKeyboards(0)
    }

    @Test
    fun `leaves the keyboard closed over a verdict`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("school"))
        tapField()

        tapCheck()
        answer(shown, ReviewUiState.ReviewStep.Correct(retainedLesson = null))

        assertOpenKeyboards(0)
    }

    @Test
    fun `opens the keyboard for a learner who taps the field after a near-miss`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(recallTyped("shcool"))
        tapField()
        tapCheck()
        answer(shown, ReviewUiState.ReviewStep.NearMiss)
        composeRule.mainClock.advanceTimeBy(PAST_A_DOUBLE_TAP_MILLIS)

        tapField()

        assertOpenKeyboards(1)
    }

    @Test
    fun `opens the keyboard for a learner who taps the field after a cut`() {
        drawAnsweringAtOnce(recallTyped("school"), ReviewUiState.ReviewStep.Unreachable)
        tapField()
        tapCheck()
        composeRule.mainClock.advanceTimeBy(PAST_A_DOUBLE_TAP_MILLIS)

        tapField()

        assertOpenKeyboards(1)
    }

    @Test
    fun `leaves the keyboard closed over a sentence's cut that comes back after the wait is drawn`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(writtenSentence)
        tapField()

        tapCheck()
        answer(shown, ReviewUiState.ReviewStep.Unreachable)

        assertOpenKeyboards(0)
    }

    @Test
    fun `leaves the keyboard closed over a sentence's cut that comes back before the wait is drawn`() {
        drawAnsweringAtOnce(writtenSentence, ReviewUiState.ReviewStep.Unreachable)
        tapField()

        tapCheck()

        assertOpenKeyboards(0)
    }

    private fun drawWaiting(answering: ReviewUiState.Reviewing): MutableState<ReviewUiState.Reviewing> =
        drawAnsweringAtOnce(answering, ReviewUiState.ReviewStep.Checking)

    private fun drawAnsweringAtOnce(
        answering: ReviewUiState.Reviewing,
        stepOnceSent: ReviewUiState.ReviewStep,
    ): MutableState<ReviewUiState.Reviewing> {
        val shown: MutableState<ReviewUiState.Reviewing> = mutableStateOf(answering)
        composeRule.setContent {
            MyGameTheme {
                InterceptPlatformTextInput(countingKeyboards) {
                    ReviewScreen(
                        state = shown.value,
                        onIntent = { intent: ReviewIntent ->
                            if (intent == ReviewIntent.CheckTapped) {
                                shown.value = shown.value.copy(step = stepOnceSent)
                            }
                        },
                        navigation = nowhere,
                    )
                }
            }
        }
        return shown
    }

    private fun tapField() {
        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        assertOpenKeyboards(1)
    }

    private fun tapCheck() {
        composeRule.onNode(wayOn("Comprobar")).performScrollTo().performClick()
    }

    private fun answer(shown: MutableState<ReviewUiState.Reviewing>, step: ReviewUiState.ReviewStep) {
        composeRule.runOnIdle { shown.value = shown.value.copy(step = step) }
    }

    private fun dealNextRecall(shown: MutableState<ReviewUiState.Reviewing>) {
        composeRule.runOnIdle {
            shown.value = recallTyped("").copy(walked = 1, card = nextRecall, isDealtFromStack = true)
        }
    }

    private fun assertOpenKeyboards(expected: Int) {
        composeRule.runOnIdle { assertEquals("open keyboards", expected, openKeyboards) }
    }

    private fun recallTyped(typed: String): ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = ReviewUiState.ReviewCard.Recall(
            wordId = homeRecall.wordId,
            gloss = homeRecall.gloss,
            gappedFrame = homeRecall.gappedFrame,
            typed = typed,
            hint = null,
            openSpan = null,
            listen = quietListen,
        ),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )

    private val nextRecall: ReviewUiState.ReviewCard.Recall = ReviewUiState.ReviewCard.Recall(
        wordId = coffeeRecall.wordId,
        gloss = coffeeRecall.gloss,
        gappedFrame = coffeeRecall.gappedFrame,
        typed = "",
        hint = null,
        openSpan = null,
        listen = quietListen,
    )

    private val writtenSentence: ReviewUiState.Reviewing =
        recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = TYPED_SENTENCE)

    private companion object {
        const val PAST_A_DOUBLE_TAP_MILLIS: Long = 1_000
    }
}
