package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.feature.learning.reviews.sentence.recallingSentence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalComposeUiApi::class, ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h400dp")
class ReviewHintKeyboardTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReviewIntent> = mutableListOf()

    private val keyboards: MutableList<String> = mutableListOf()

    private val recordingKeyboards: PlatformTextInputInterceptor =
        PlatformTextInputInterceptor { request: PlatformTextInputMethodRequest, session: PlatformTextInputSession ->
            keyboards += OPENED
            try {
                session.startInputMethod(request)
            } finally {
                keyboards += CLOSED
            }
        }

    @Test
    fun `leaves the keyboard as it was over a recall's hint`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()

        askForAHint()
        answer(shown, hinted(shown.value))

        assertEquals(listOf(OPENED), keyboards)
    }

    @Test
    fun `leaves the keyboard as it was over a sentence's hint`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedSentence)
        tapField()

        askForAHint()
        answer(shown, hinted(shown.value))

        assertEquals(listOf(OPENED), keyboards)
    }

    @Test
    fun `leaves the keyboard as it was over a recall's hint cut after the wait is drawn`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()

        askForAHint()
        answer(shown, cut(shown.value))

        assertEquals(listOf(OPENED), keyboards)
    }

    @Test
    fun `leaves the keyboard as it was over a sentence's hint cut after the wait is drawn`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedSentence)
        tapField()

        askForAHint()
        answer(shown, cut(shown.value))

        assertEquals(listOf(OPENED), keyboards)
    }

    @Test
    fun `leaves the keyboard as it was over a recall's hint cut before the wait is drawn`() {
        draw(typedRecall, onceAsked = ::cut)
        tapField()

        askForAHint()

        assertEquals(listOf(OPENED), keyboards)
    }

    @Test
    fun `leaves the keyboard as it was over a sentence's hint cut before the wait is drawn`() {
        draw(typedSentence, onceAsked = ::cut)
        tapField()

        askForAHint()

        assertEquals(listOf(OPENED), keyboards)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `brings a recall's hint into view at the largest font scale`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()

        askForAHint()
        answer(shown, hinted(shown.value))

        assertWhollyInView(SECOND_HINT_LINE)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `brings a sentence's hint into view at the largest font scale`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedSentence)
        tapField()

        askForAHint()
        answer(shown, hinted(shown.value))

        assertWhollyInView(SECOND_HINT_LINE)
    }

    @Test
    fun `brings the line of a recall's hint cut after the wait is drawn into view`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()

        askForAHint()
        answer(shown, cut(shown.value))

        assertWhollyInView(CUT_LINE)
    }

    @Test
    fun `brings the line of a sentence's hint cut after the wait is drawn into view`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedSentence)
        tapField()

        askForAHint()
        answer(shown, cut(shown.value))

        assertWhollyInView(CUT_LINE)
    }

    @Test
    fun `brings the line of a recall's hint cut before the wait is drawn into view`() {
        draw(typedRecall, onceAsked = ::cut)
        tapField()

        askForAHint()

        assertWhollyInView(CUT_LINE)
    }

    @Test
    fun `brings the line of a sentence's hint cut before the wait is drawn into view`() {
        draw(typedSentence, onceAsked = ::cut)
        tapField()

        askForAHint()

        assertWhollyInView(CUT_LINE)
    }

    @Test
    fun `brings the line of a hint cut a second time into view`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        askForAHint()
        answer(shown, cut(shown.value))

        askForAHint()
        answer(shown, cut(shown.value))

        assertWhollyInView(CUT_LINE)
    }

    @Test
    fun `brings the line of a refused hint into view`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()

        askForAHint()
        answer(shown, shown.value.copy(step = ReviewUiState.ReviewStep.Refused(ReviewRefusal.ReviewNotDue)))

        assertWhollyInView("Volver a intentarlo")
    }

    @Test
    fun `sends nothing and keeps the keyboard for the done key while a hint is awaited`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()
        askForAHint()

        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.waitForIdle()

        assertEquals(listOf(OPENED), keyboards)
        assertEquals(listOf<ReviewIntent>(ReviewIntent.HintTapped), intents)
        assertEquals(ReviewUiState.ReviewStep.Hinting, shown.value.step)
    }

    @Test
    fun `lets the learner go on typing in the recall while a hint is awaited`() {
        drawWaiting(typedRecall)
        tapField()
        askForAHint()

        composeRule.onNode(hasSetTextAction()).performTextInput("m")

        assertEquals(1, intents.filterIsInstance<ReviewIntent.AnswerChanged>().size)
    }

    @Test
    fun `lets the learner go on typing in the sentence while a hint is awaited`() {
        drawWaiting(typedSentence)
        tapField()
        askForAHint()

        composeRule.onNode(hasSetTextAction()).performTextInput(" you")

        assertEquals(1, intents.filterIsInstance<ReviewIntent.AnswerChanged>().size)
    }

    @Test
    fun `keeps the cursor where it was once a hint comes back`() {
        val shown: MutableState<ReviewUiState.Reviewing> = drawWaiting(typedRecall)
        tapField()
        composeRule.onNode(hasSetTextAction()).performTextInputSelection(TextRange(1))

        askForAHint()
        answer(shown, hinted(shown.value))

        val field: SemanticsNode = composeRule.onNode(hasSetTextAction()).fetchSemanticsNode()
        assertEquals("ho", field.config[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(1), field.config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun `announces the hint to TalkBack`() {
        draw(hinted(typedRecall), onceAsked = ::cut)

        composeRule.onNode(hasText(FIRST_HINT_LINE) and isAnnounced).assertExists()
    }

    private val isAnnounced: SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            .let { announced: SemanticsMatcher -> announced or hasAnyAncestor(announced) }

    private val typedRecall: ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = ReviewUiState.ReviewCard.Recall(
            wordId = homeRecall.wordId,
            gloss = homeRecall.gloss,
            gappedFrame = homeRecall.gappedFrame,
            typed = "ho",
            hint = null,
            openSpan = null,
        ),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )

    private val typedSentence: ReviewUiState.Reviewing =
        recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = "When do")

    private fun cut(asked: ReviewUiState.Reviewing): ReviewUiState.Reviewing =
        asked.copy(step = ReviewUiState.ReviewStep.Unreachable)

    private fun hinted(asked: ReviewUiState.Reviewing): ReviewUiState.Reviewing {
        val giveUp = ReviewHint(
            words = listOf(
                ReviewHintWord(firstLetter = "g", letterCount = 4),
                ReviewHintWord(firstLetter = "u", letterCount = 2),
            ),
        )
        val card: ReviewUiState.ReviewCard = when (val asking: ReviewUiState.ReviewCard = asked.card) {
            is ReviewUiState.ReviewCard.Recognition -> asking
            is ReviewUiState.ReviewCard.Recall -> asking.copy(hint = giveUp)
            is ReviewUiState.ReviewCard.Sentence -> asking.copy(hint = giveUp)
        }
        return asked.copy(card = card, step = ReviewUiState.ReviewStep.Answering)
    }

    private fun drawWaiting(asking: ReviewUiState.Reviewing): MutableState<ReviewUiState.Reviewing> =
        draw(asking, onceAsked = { asked: ReviewUiState.Reviewing ->
            asked.copy(step = ReviewUiState.ReviewStep.Hinting)
        })

    private fun draw(
        asking: ReviewUiState.Reviewing,
        onceAsked: (ReviewUiState.Reviewing) -> ReviewUiState.Reviewing,
    ): MutableState<ReviewUiState.Reviewing> {
        val shown: MutableState<ReviewUiState.Reviewing> = mutableStateOf(asking)
        composeRule.setContent {
            MyGameTheme {
                InterceptPlatformTextInput(recordingKeyboards) {
                    ReviewScreen(
                        state = shown.value,
                        onIntent = { intent: ReviewIntent ->
                            intents += intent
                            if (intent == ReviewIntent.HintTapped) shown.value = onceAsked(shown.value)
                        },
                        onDone = {},
                    )
                }
            }
        }
        return shown
    }

    private fun tapField() {
        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals(listOf(OPENED), keyboards) }
    }

    private fun askForAHint() {
        composeRule.onNodeWithText("Pedir una pista").performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun answer(shown: MutableState<ReviewUiState.Reviewing>, answered: ReviewUiState.Reviewing) {
        composeRule.runOnIdle { shown.value = answered }
        composeRule.waitForIdle()
    }

    private fun assertWhollyInView(line: String) {
        val screen: Rect = composeRule.onAllNodes(isRoot()).onFirst().fetchSemanticsNode().boundsInRoot
        val drawn: SemanticsNode = composeRule.onNodeWithText(line).fetchSemanticsNode()
        val top: Float = drawn.positionInRoot.y
        val bottom: Float = top + drawn.size.height
        assertTrue("$line is drawn from $top to $bottom of $screen", top >= screen.top && bottom <= screen.bottom)
    }

    private companion object {
        const val OPENED: String = "opened"
        const val CLOSED: String = "closed"
        const val CUT_LINE: String = "No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento."
        const val FIRST_HINT_LINE: String = "Empieza por «g» y tiene 4 letras."
        const val SECOND_HINT_LINE: String = "Empieza por «u» y tiene 2 letras."
    }
}
