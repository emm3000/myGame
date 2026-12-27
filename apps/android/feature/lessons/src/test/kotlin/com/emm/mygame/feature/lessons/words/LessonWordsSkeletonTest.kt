package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.emm.mygame.core.designsystem.frame.SKELETON_BLOCK
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonWordsSkeletonTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var state: LessonWordsUiState by mutableStateOf(LessonWordsUiState.Loading)

    private val reading: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        number = 1,
        theme = "A day at work",
        words = listOf(homeWord),
        index = 0,
        outLoudWords = listOf(homeWord),
        keptCount = 0,
        shownSupport = null,
        voice = quietVoice,
    )

    @Test
    fun `shows the words skeleton when the read is slow`() {
        drawLoading()

        composeRule.mainClock.advanceTimeBy(pastReveal)

        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true).assertCountEquals(3)
    }

    @Test
    fun `the skeleton of a lesson starts with the word's block`() {
        drawLoading()

        composeRule.mainClock.advanceTimeBy(pastReveal)

        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true)
            .onFirst()
            .assertHeightIsEqualTo(MyGameSizes.placeCard)
    }

    @Test
    fun `the skeleton of a practice starts with the switch over its sentence`() {
        drawLoading(visit = LessonVisit.Practice)

        composeRule.mainClock.advanceTimeBy(pastReveal)

        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true)
            .onFirst()
            .assertHeightIsEqualTo(MyGameSizes.control)
    }

    @Test
    fun `draws no skeleton when the words answer inside the reveal delay`() {
        drawLoading()
        composeRule.mainClock.advanceTimeBy(beforeReveal)

        answer()
        val drawnAtTheAnswer: Int = drawnBlocks()
        composeRule.mainClock.advanceTimeBy(pastReveal)

        assertEquals(listOf(0, 0), listOf(drawnAtTheAnswer, drawnBlocks()))
        composeRule.onNodeWithText(CONTENT).assertExists()
    }

    @Test
    fun `keeps the skeleton for the minimum hold when the words answer just after it appears`() {
        drawLoading()
        composeRule.mainClock.advanceTimeBy(pastReveal)

        answer()
        composeRule.mainClock.advanceTimeBy(insideHold)

        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true).assertCountEquals(3)
        composeRule.onAllNodesWithText(CONTENT).assertCountEquals(0)
    }

    @Test
    fun `draws the reading line once the read is slower than the reveal delay`() {
        drawLoading()
        composeRule.mainClock.advanceTimeBy(beforeReveal)
        val drawnBeforeTheReveal: Int = drawnReadingLines()

        composeRule.mainClock.advanceTimeBy(pastReveal - beforeReveal)

        assertEquals(listOf(0, 1), listOf(drawnBeforeTheReveal, drawnReadingLines()))
    }

    @Test
    fun `speaks the reading line in a polite live region`() {
        drawLoading()

        composeRule.mainClock.advanceTimeBy(pastReveal)

        composeRule.onNodeWithContentDescription(READING_LINE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    private fun drawLoading(visit: LessonVisit = firstStudy) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state,
                    visit = visit,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
    }

    private fun answer() {
        state = reading
        composeRule.mainClock.advanceTimeByFrame()
    }

    private fun drawnReadingLines(): Int =
        composeRule.onAllNodesWithText(READING_LINE, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun drawnBlocks(): Int =
        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true).fetchSemanticsNodes().size

    private companion object {
        const val READING_LINE: String = "Estamos leyendo tus lecciones…"
        const val CONTENT: String = "This is my home."
        const val FRAME_MARGIN: Long = 50
        val beforeReveal: Long = MyGameTransitions.REVEAL_MILLIS - FRAME_MARGIN
        val pastReveal: Long = MyGameTransitions.REVEAL_MILLIS + FRAME_MARGIN
        val insideHold: Long = MyGameTransitions.HOLD_MILLIS - 2 * FRAME_MARGIN
    }
}
