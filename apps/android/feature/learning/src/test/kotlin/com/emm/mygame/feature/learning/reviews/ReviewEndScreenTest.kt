package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.frame.BLOCK_HUE
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
class ReviewEndScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var homeTaps: Int = 0

    private val theBlock: SemanticsMatcher = SemanticsMatcher.keyIsDefined(BLOCK_HUE)

    @Test
    fun `Go home opens Home from the review's end`() {
        draw(nothingDue(sitting = null))

        composeRule.onNode(wayOn(GO_HOME)).performScrollTo().performClick()

        assertEquals(1, homeTaps)
    }

    @Test
    fun `Go home opens Home for a player with no cards`() {
        draw(ReviewUiState.NoCards)

        composeRule.onNode(wayOn(GO_HOME)).performScrollTo().performClick()

        assertEquals(1, homeTaps)
    }

    @Test
    fun `draws no next review, which the Report states`() {
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.English)) {
                    ReviewScreen(state = nothingDue(sitting = null), onIntent = {}, navigation = nowhere)
                }
            }
        }

        composeRule.onAllNodes(hasText("Next review:", substring = true) and isPlaced, useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `keeps the nothing-due line on the card at the review's end`() {
        draw(nothingDue(sitting = null))

        composeRule.onNodeWithText("No tienes nada que repasar ahora.").assertIsDisplayed()
    }

    @Test
    fun `draws one way on, in the review's flow, at the review's end`() {
        draw(nothingDue(sitting = null))

        composeRule.onAllNodesWithTag(INK_PILL).assertCountEquals(1)
        composeRule.onNode(wayOn(GO_HOME) and inScroll).assertExists()
    }

    @Test
    fun `names the lesson that finished during the reviews`() {
        draw(ReviewUiState.LessonReady(lesson = lessonTwo, number = 2))

        composeRule.onNode(hasText("La lección 2 está lista") and hasAnyAncestor(theBlock)).assertIsDisplayed()
    }

    @Test
    fun `sets the finished lesson on its place in the curriculum`() {
        draw(ReviewUiState.LessonReady(lesson = lessonTwo, number = 2))

        composeRule.onNode(SemanticsMatcher.expectValue(BLOCK_HUE, MyGameBlockHue.Mint)).assertIsDisplayed()
    }

    @Test
    fun `Go home opens Home once a lesson finishes during the reviews`() {
        draw(ReviewUiState.LessonReady(lesson = lessonTwo, number = 2))

        composeRule.onNode(wayOn(GO_HOME)).performScrollTo().performClick()

        assertEquals(1, homeTaps)
    }

    @Test
    fun `names no lesson while the learner is unread`() {
        draw(ReviewUiState.LessonReady(lesson = lessonTwo, number = null))

        composeRule.onAllNodesWithText("La lección", substring = true).assertCountEquals(0)
    }

    @Test
    fun `sets the retained lesson's words in English`() {
        draw(lessonTwoRetained)

        val retainedLine: String = "Ya sabes todas las palabras de la lección 2: home, school"
        val words: AnnotatedString = layoutOf(retainedLine).layoutInput.text

        val english: AnnotatedString.Range<*> = words.spanStyles.single()
        assertEquals(LocaleList("en"), (english.item as SpanStyle).localeList)
        assertEquals("home, school", words.text.substring(english.start, english.end))
    }

    private fun nothingDue(sitting: ReviewUiState.SittingEnd?): ReviewUiState.NothingDue =
        ReviewUiState.NothingDue(
            dueAt = firstReadAt + 9.minutes,
            isReviewDue = false,
            sitting = sitting,
            wayOn = ReviewUiState.EndWayOn.Home,
            isTalkOffered = false,
        )

    private val lessonTwoRetained: ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = ReviewUiState.ReviewCard.Recall(
            wordId = homeRecall.wordId,
            gloss = homeRecall.gloss,
            gappedFrame = homeRecall.gappedFrame,
            typed = "home",
            hint = null,
            openSpan = null,
            listen = quietListen,
        ),
        step = ReviewUiState.ReviewStep.Correct(
            retainedLesson = ReviewUiState.RetainedLesson(number = 2, words = listOf("home", "school")),
        ),
        isDealtFromStack = false,
    )

    private fun layoutOf(text: String): TextLayoutResult {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNode(hasText(text) and isPlaced, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.first()
    }

    private companion object {
        const val GO_HOME: String = "Ir a Inicio"
    }

    private fun draw(state: ReviewUiState) {
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(state = state, onIntent = {}, navigation = nowhere.copy(onHomeOpen = { homeTaps += 1 }))
            }
        }
    }
}
