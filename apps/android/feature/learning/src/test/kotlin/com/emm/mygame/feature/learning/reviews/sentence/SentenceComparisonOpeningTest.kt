package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.quietListen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w891dp-h891dp")
class SentenceComparisonOpeningTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val restoration: StateRestorationTester = StateRestorationTester(composeRule)

    private val shown: MutableState<ReviewUiState> =
        mutableStateOf(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))

    private var window: DpSize = smallPhone

    @Test
    fun `opens with its question and both grades in view on a small phone`() {
        open(phone = smallPhone)

        assertGradesInView()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `opens with its question and both grades in view on a small phone at the largest font scale`() {
        open(phone = smallPhone)

        assertGradesInView()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `opens with its question and both grades in view at the largest font scale with no scaffold`() {
        open(phone = phone, language = noScaffold)

        assertGradesInView(
            question = "Did you have the word “such as”?",
            grades = listOf("I had the word", "I didn't have the word"),
        )
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `opens with its question and both grades in view on its side at the largest font scale`() {
        open(phone = phoneOnItsSide)

        assertGradesInView()
    }

    @Test
    fun `opens at its top where it all fits`() {
        open(phone = phone)

        composeRule.onNodeWithText("Repaso").assertIsDisplayed()
        assertGradesInView()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `opens at its grades when it is the first review read`() {
        shown.value = ReviewUiState.Loading
        open(phone = smallPhone)

        assertGradesInView()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `leaves the learner's scroll alone when the voice starts`() {
        open(phone = smallPhone)
        scrollToTheTop()

        val sounding: ReviewUiState.ListenState = quietListen.copy(isSounding = true)
        composeRule.runOnIdle { shown.value = recallingSentence(stage = longStage, listen = sounding) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Repaso").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `keeps its question and both grades in view when the phone is turned on its side`() {
        open(phone = phone)

        turnTo(phoneOnItsSide)

        assertGradesInView()
    }

    @Test
    fun `brings its question and both grades into view when a phone it fitted is turned on its side`() {
        open(phone = phone)

        turnTo(phoneOnItsSide)

        assertGradesInView()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `leaves the learner's scroll alone when the phone is turned on its side`() {
        open(phone = phone)
        scrollToTheTop()

        turnTo(phoneOnItsSide)

        composeRule.onNodeWithText("Repaso").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `opens at its grades again once the reviews are read again after a restore`() {
        open(phone = smallPhone)
        scrollToTheTop()
        composeRule.runOnIdle { shown.value = ReviewUiState.Loading }

        restoration.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { shown.value = comparing }
        composeRule.waitForIdle()

        assertGradesInView()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `opens the next card at its top after a comparison`() {
        open(phone = smallPhone)

        val nextCard: ReviewUiState.Reviewing =
            recallingSentence(stage = ReviewUiState.SentenceStage.Reading).copy(walked = 1)
        composeRule.runOnIdle { shown.value = nextCard }

        composeRule.onNodeWithText("Repaso").assertIsDisplayed()
    }

    private fun open(phone: DpSize, language: CopyLanguage = spanishScaffold) {
        window = phone
        restoration.setContent {
            val drawnIn: DpSize = remember { window }
            ProvideCopyLanguage(language = language) {
                MyGameTheme {
                    Box(modifier = Modifier.size(drawnIn)) {
                        ReviewScreen(state = shown.value, onIntent = {}, onDone = {})
                    }
                }
            }
        }
        composeRule.runOnIdle { shown.value = comparing }
        composeRule.waitForIdle()
    }

    private fun turnTo(turned: DpSize) {
        window = turned
        restoration.emulateSavedInstanceStateRestore()
    }

    private fun scrollToTheTop() {
        composeRule.onNodeWithText("Repaso").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("No tenía la palabra").assertIsNotDisplayed()
    }

    private fun assertGradesInView(
        question: String = "¿Tenías la palabra «such as»?",
        grades: List<String> = listOf("Tenía la palabra", "No tenía la palabra"),
    ) {
        val page: Rect = composeRule.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot
        (grades + question).forEach { line: String ->
            val drawn: SemanticsNode = composeRule.onNode(hasText(line)).fetchSemanticsNode()
            val top: Float = drawn.positionInRoot.y
            val bottom: Float = top + drawn.size.height
            assertTrue("$line is drawn from $top to $bottom of $page", top >= page.top && bottom <= page.bottom)
        }
    }

    private val longStage: ReviewUiState.SentenceStage = ReviewUiState.SentenceStage.Compared(
        SentenceComparison(
            word = "such as",
            frame = listOf(
                SentenceComparison.FrameSpan(text = "The town needs workers for places ", isMissed = false),
                SentenceComparison.FrameSpan(text = "such as", isMissed = true),
                SentenceComparison.FrameSpan(text = " the farm and the factory.", isMissed = false),
            ),
            typed = listOf(
                SentenceComparison.TypedSpan(text = "The town needs workers for places ", isExtra = false),
                SentenceComparison.TypedSpan(text = "like", isExtra = true),
                SentenceComparison.TypedSpan(text = " the farm and the factory.", isExtra = false),
            ),
        ),
    )

    private val comparing: ReviewUiState.Reviewing = recallingSentence(stage = longStage)

    private val spanishScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private companion object {
        val phone: DpSize = DpSize(width = 411.dp, height = 891.dp)
        val phoneOnItsSide: DpSize = DpSize(width = 891.dp, height = 411.dp)
        val smallPhone: DpSize = DpSize(width = 360.dp, height = 640.dp)
    }
}
