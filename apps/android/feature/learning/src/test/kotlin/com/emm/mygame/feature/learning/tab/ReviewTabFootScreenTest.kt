package com.emm.mygame.feature.learning.tab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h514dp")
class ReviewTabFootScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val navigation: ReviewTabNavigation = ReviewTabNavigation(
        onReviewsOpen = {},
        onTalkOpen = {},
        onPracticeOpen = {},
        onLessonOpen = {},
        onTextOpen = {},
        onHomeOpen = {},
    )

    private val listed: ReviewTabUiState.ToWorkOn? =
        learnerWordsOf(deadline, reason, bug, keptCount = 2).toWorkOnShown()

    private val tryAgain: SemanticsMatcher = hasText("Volver a intentarlo") and hasClickAction()

    private var toWorkOn: ReviewTabUiState.ToWorkOn? by mutableStateOf(listed)

    @Test
    fun `at the foot of Review, a read again that answers moves nothing above the list`() {
        assertCardHoldsThrough(ReviewTabUiState.ToWorkOn.Reading, listed)
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `at the foot of Review, a read again that answers moves nothing above the list at double font`() {
        assertCardHoldsThrough(ReviewTabUiState.ToWorkOn.Reading, listed)
    }

    @Test
    fun `at the foot of Review, a read that fails moves nothing above the list`() {
        assertCardHoldsThrough(ReviewTabUiState.ToWorkOn.Unreachable)
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `at the foot of Review, a read that fails moves nothing above the list at double font`() {
        assertCardHoldsThrough(ReviewTabUiState.ToWorkOn.Unreachable)
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `at the foot of Review with no text, a read that fails moves nothing above the list`() {
        assertCardHoldsThrough(ReviewTabUiState.ToWorkOn.Unreachable, texts = emptyList())
    }

    @Test
    fun `at the foot of Review, a read again that finds no word to work on moves nothing above the list`() {
        assertCardHoldsThrough(ReviewTabUiState.ToWorkOn.Reading, null)
    }

    @Test
    fun `while Review reads its words again, no open text takes the place of Try again`() {
        toWorkOn = ReviewTabUiState.ToWorkOn.Unreachable
        show(texts = listOf(newestText, oldestText))
        val placeOfTryAgain: Rect = composeRule.onNode(tryAgain).fetchSemanticsNode().boundsInRoot
        composeRule.mainClock.autoAdvance = false

        composeRule.onNode(tryAgain).performClick()
        val textsWhileReading: List<Rect> = List(FRAMES_WHILE_READING) {
            composeRule.mainClock.advanceTimeByFrame()
            boundsOf(newestText)
        }

        assertEquals(emptyList<Rect>(), textsWhileReading.filter(placeOfTryAgain::overlaps))
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `a second failed read shows its error on screen`() {
        show(texts = listOf(newestText, oldestText))
        toWorkOn = ReviewTabUiState.ToWorkOn.Unreachable
        composeRule.onNode(tryAgain).performScrollTo().performClick()
        scrollToTheFoot()

        toWorkOn = ReviewTabUiState.ToWorkOn.Unreachable
        composeRule.mainClock.advanceTimeBy(SETTLED_MILLIS)

        composeRule.onNode(tryAgain).assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 2.0f)
    fun `an answer with no words leaves part of Review on screen`() {
        show(texts = emptyList())
        scrollToTheFoot()

        toWorkOn = null
        composeRule.mainClock.advanceTimeBy(SETTLED_MILLIS)

        composeRule.onNode(hasText("No tienes repasos pendientes ahora."), useUnmergedTree = true).assertIsDisplayed()
    }

    private fun boundsOf(text: LearnerSnapshot.TextTitle): Rect =
        composeRule.onNode(hasText(text.title) and hasClickAction()).fetchSemanticsNode().boundsInRoot

    private fun scrollToTheFoot() {
        repeat(3) { composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() } }
    }

    private fun assertCardHoldsThrough(
        vararg next: ReviewTabUiState.ToWorkOn?,
        texts: List<LearnerSnapshot.TextTitle> = listOf(newestText),
    ) {
        show(texts)
        val unscrolled: Float = topOfCard()
        scrollToTheFoot()
        val atTheFoot: Float = topOfCard()
        assertTrue("the tab did not scroll", atTheFoot < unscrolled)

        val tops: List<Float> = next.map { drawn: ReviewTabUiState.ToWorkOn? ->
            toWorkOn = drawn
            composeRule.mainClock.advanceTimeBy(SETTLED_MILLIS)
            topOfCard()
        }

        assertEquals(next.map { atTheFoot }, tops)
    }

    private fun topOfCard(): Float =
        composeRule.onNode(hasText("No tienes repasos pendientes ahora."), useUnmergedTree = true)
            .fetchSemanticsNode()
            .positionInRoot
            .y

    private fun show(texts: List<LearnerSnapshot.TextTitle>) {
        val read: LearnerSnapshot =
            learnerOf(LearnerNextStep.CaughtUp(text = null), nextDueAt = readInstant + 9.hours, texts = texts)
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
                    ReviewTabScreen(
                        state = read.reviewTabAt(now = readInstant, gap = Duration.ZERO, toWorkOn = toWorkOn),
                        onIntent = { toWorkOn = ReviewTabUiState.ToWorkOn.Reading },
                        navigation = navigation,
                    )
                }
            }
        }
    }

    private companion object {
        const val SETTLED_MILLIS: Long = 2_000
        const val FRAMES_WHILE_READING: Int = 60
    }
}
