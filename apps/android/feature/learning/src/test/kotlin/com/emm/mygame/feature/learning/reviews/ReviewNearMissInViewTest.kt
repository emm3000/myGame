package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.sentence.recallingSentence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
class ReviewNearMissInViewTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val spanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val pageHeight: MutableState<Dp> = mutableStateOf(640.dp)

    private val typedRecall: ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = (reviewCardOf(homeRecall, quietListen) as ReviewUiState.ReviewCard.Recall).copy(typed = "hoem"),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )

    private val typedSentence: ReviewUiState.Reviewing =
        recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = "When do you go hoem?")

    @Test
    fun `a recall's near-miss brings its whole line into view in Spanish`() {
        missFromTheField(draw(typedRecall, spanish))

        composeRule.assertWhollyInView(SPANISH_LINE)
    }

    @Test
    fun `a recall's near-miss brings its button into view in Spanish`() {
        missFromTheField(draw(typedRecall, spanish))

        composeRule.assertWhollyInView("Comprobar")
    }

    @Test
    fun `a recall's near-miss brings its whole line into view under none`() {
        missFromTheField(draw(typedRecall, noScaffold))

        composeRule.assertWhollyInView(ENGLISH_LINE)
    }

    @Test
    fun `a recall's near-miss brings its button into view under none`() {
        missFromTheField(draw(typedRecall, noScaffold))

        composeRule.assertWhollyInView("Check")
    }

    @Test
    fun `a sentence's near-miss brings its whole line into view in Spanish`() {
        missFromTheField(draw(typedSentence, spanish))

        composeRule.assertWhollyInView(SPANISH_LINE)
    }

    @Test
    fun `a sentence's near-miss brings its button into view in Spanish`() {
        missFromTheField(draw(typedSentence, spanish))

        composeRule.assertWhollyInView("Comprobar")
    }

    @Test
    fun `a sentence's near-miss brings its whole line into view under none`() {
        missFromTheField(draw(typedSentence, noScaffold))

        composeRule.assertWhollyInView(ENGLISH_LINE)
    }

    @Test
    fun `a sentence's near-miss brings its button into view under none`() {
        missFromTheField(draw(typedSentence, noScaffold))

        composeRule.assertWhollyInView("Check")
    }

    @Test
    fun `a second near-miss in a row brings its button into view again`() {
        val shown: MutableState<ReviewUiState.Reviewing> = draw(typedRecall, spanish)
        missFromTheField(shown)
        composeRule.waitPastADoubleTap()

        missFromTheField(shown)

        composeRule.assertWhollyInView("Comprobar")
    }

    @Test
    @Config(qualifiers = "+w360dp-h950dp")
    fun `a near-miss already whole in view leaves the page where it was`() {
        pageHeight.value = 950.dp
        val shown: MutableState<ReviewUiState.Reviewing> = draw(typedSentence, spanish)
        composeRule.onNode(hasSetTextAction()).performClick()
        val beforeTheMiss: Float = pageScroll()

        miss(shown)

        composeRule.assertWhollyInView("Comprobar")
        assertEquals(beforeTheMiss, pageScroll())
    }

    @Test
    fun `the field stays in view over the keyboard a second try opens`() {
        missFromTheField(draw(typedRecall, spanish))
        composeRule.waitPastADoubleTap()

        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        composeRule.runOnIdle { pageHeight.value = HEIGHT_OVER_THE_KEYBOARD }
        composeRule.waitForIdle()

        val field: SemanticsNode = composeRule.onNode(hasSetTextAction()).assertIsFocused().fetchSemanticsNode()
        val top: Float = field.positionInRoot.y
        val bottom: Float = top + field.size.height
        val keyboardTop: Float = with(composeRule.density) { HEIGHT_OVER_THE_KEYBOARD.toPx() }
        assertTrue("the field is drawn from $top to $bottom over $keyboardTop", top >= 0f && bottom <= keyboardTop)
    }

    private fun draw(
        answering: ReviewUiState.Reviewing,
        language: CopyLanguage,
    ): MutableState<ReviewUiState.Reviewing> {
        val shown: MutableState<ReviewUiState.Reviewing> = mutableStateOf(answering)
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    Box(modifier = Modifier.height(pageHeight.value)) {
                        ReviewScreen(
                            state = shown.value,
                            onIntent = { intent: ReviewIntent ->
                                if (intent == ReviewIntent.CheckTapped) {
                                    shown.value = shown.value.copy(step = ReviewUiState.ReviewStep.Checking)
                                }
                            },
                            navigation = nowhere,
                        )
                    }
                }
            }
        }
        return shown
    }

    private fun missFromTheField(shown: MutableState<ReviewUiState.Reviewing>) {
        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        miss(shown)
    }

    private fun miss(shown: MutableState<ReviewUiState.Reviewing>) {
        composeRule.onNode(hasSetTextAction()).performImeAction()
        composeRule.runOnIdle { shown.value = shown.value.copy(step = ReviewUiState.ReviewStep.NearMiss) }
        composeRule.waitForIdle()
    }

    private fun pageScroll(): Float = composeRule.onNode(hasScrollAction() and !hasSetTextAction())
        .fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange]
        .value()

    private companion object {
        val HEIGHT_OVER_THE_KEYBOARD: Dp = 360.dp

        const val SPANISH_LINE: String = "Casi. Revisa cómo se escribe y vuelve a comprobar."

        const val ENGLISH_LINE: String = "Almost. Check the spelling and try again."
    }
}
