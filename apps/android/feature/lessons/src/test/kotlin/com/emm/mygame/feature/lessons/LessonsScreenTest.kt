package com.emm.mygame.feature.lessons

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import com.emm.mygame.core.designsystem.control.GO_OUTLINED_PILL
import com.emm.mygame.core.designsystem.frame.SKELETON_BLOCK
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.PathCounts
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LessonsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonsIntent> = mutableListOf()

    private val readyLesson: LessonsUiState.LessonCard = LessonsUiState.LessonCard(
        lesson = firstLesson,
        number = 1,
        theme = "A day at work",
        wordCount = 5,
        path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
        isStudied = false,
    )

    private val secondCard: LessonsUiState.LessonCard =
        readyLesson.copy(lesson = secondLesson, number = 2, theme = "Messages to the team")

    private val idleLessons: LessonsUiState.Content = LessonsUiState.Content(
        lessons = listOf(readyLesson),
        texts = emptyList(),
        start = LessonsUiState.LessonRequestStatus.Idle,
        bandLines = emptyList(),
        reviews = LessonsUiState.ReviewsLine.NoneDue(nextReview = null),
    )

    private val lessonOpens: MutableList<LessonId> = mutableListOf()

    private fun showSlowRead() {
        show(LessonsUiState.Loading)
        composeRule.mainClock.advanceTimeBy(MyGameTransitions.REVEAL_MILLIS + REVEAL_MARGIN_MILLIS)
    }

    private fun drawnReadingLines(): Int =
        composeRule.onAllNodesWithText(READING_LINE, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun show(state: LessonsUiState) {
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(
                    state = state,
                    onIntent = { intent: LessonsIntent -> intents += intent },
                    onLessonOpen = { lesson: LessonId -> lessonOpens += lesson },
                    onTextOpen = {},
                    onReviewsOpen = {},
                )
            }
        }
    }

    private fun showing(line: String) {
        composeRule.onNodeWithText(line).performScrollTo().assertIsDisplayed()
    }

    private fun refusedStart(refusal: LessonsUiState.StartRefusal): LessonsUiState.Content =
        idleLessons.copy(start = LessonsUiState.LessonRequestStatus.Refused(firstLesson, refusal))

    @Test
    fun `draws the skeleton's blocks while a slow read loads`() {
        showSlowRead()

        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true).assertCountEquals(5)
    }

    @Test
    fun `draws the reading line once the read is slower than the reveal delay`() {
        composeRule.mainClock.autoAdvance = false
        show(LessonsUiState.Loading)
        composeRule.mainClock.advanceTimeBy(MyGameTransitions.REVEAL_MILLIS - REVEAL_MARGIN_MILLIS)
        val drawnBeforeTheReveal: Int = drawnReadingLines()

        composeRule.mainClock.advanceTimeBy(2 * REVEAL_MARGIN_MILLIS)

        assertEquals(listOf(0, 1), listOf(drawnBeforeTheReveal, drawnReadingLines()))
    }

    @Test
    fun `speaks the reading line in a polite live region`() {
        showSlowRead()

        composeRule.onNodeWithContentDescription(READING_LINE)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun `draws a failed read with its reason`() {
        show(LessonsUiState.Failed)

        composeRule
            .onNodeWithText("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
            .assertIsDisplayed()
    }

    @Test
    fun `offers a retry on a failed read`() {
        show(LessonsUiState.Failed)

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.RetryTapped), intents)
    }

    @Test
    fun `draws lesson 1 with its theme`() {
        show(idleLessons)

        showing("Lección 1")
        showing("A day at work")
    }

    @Test
    fun `sums up a lesson with its words`() {
        show(idleLessons)

        showing("5 palabras")
    }

    @Test
    fun `counts one word in the singular`() {
        show(idleLessons.copy(lessons = listOf(readyLesson.copy(wordCount = 1))))

        showing("1 palabra")
    }

    @Test
    fun `draws the study pill on the first open lesson alone`() {
        show(idleLessons.copy(lessons = listOf(readyLesson, secondCard)))

        composeRule
            .onNodeWithTag(GO_OUTLINED_PILL)
            .assert(hasText("Estudiar la lección 1"))
    }

    @Test
    fun `starts a ready lesson from its button`() {
        show(idleLessons)

        composeRule.onNodeWithText("Estudiar la lección 1").performScrollTo().performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.StudyTapped(firstLesson)), intents)
    }

    @Test
    fun `announces a start while it waits`() {
        show(idleLessons.copy(start = LessonsUiState.LessonRequestStatus.Waiting))

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Enviando…"))
            .assertExists()
    }

    @Test
    fun `reads a lesson already studied`() {
        show(refusedStart(LessonsUiState.StartRefusal.LessonAlreadyStudied))

        showing("Ya estudiaste esa lección: sus palabras están en tu repaso.")
    }

    @Test
    fun `keeps an outage beside the lesson that asked`() {
        show(idleLessons.copy(start = LessonsUiState.LessonRequestStatus.Unreachable(firstLesson)))

        showing("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
    }

    @Test
    fun `keeps a refusal off the lesson that did not ask`() {
        show(
            idleLessons.copy(
                lessons = listOf(readyLesson, secondCard),
                start = LessonsUiState.LessonRequestStatus.Refused(
                    secondLesson,
                    LessonsUiState.StartRefusal.LessonAlreadyStudied,
                ),
            ),
        )

        composeRule
            .onAllNodesWithText("Ya estudiaste esa lección: sus palabras están en tu repaso.")
            .assertCountEquals(0)
    }

    @Test
    fun `keeps an outage off the lesson that did not ask`() {
        show(
            idleLessons.copy(
                lessons = listOf(readyLesson, secondCard),
                start = LessonsUiState.LessonRequestStatus.Unreachable(secondLesson),
            ),
        )

        composeRule
            .onAllNodesWithText("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
            .assertCountEquals(0)
    }

    @Test
    fun `marks a studied lesson and offers no button`() {
        show(idleLessons.copy(lessons = listOf(readyLesson.copy(isStudied = true))))

        showing("Estudiada")
        composeRule.onAllNodesWithText("Estudiar la lección 1", substring = true).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `a studied lesson's row at font scale 2 keeps its title on one line beside its status`() {
        show(idleLessons.copy(lessons = listOf(readyLesson.copy(isStudied = true))))

        val results: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNode(hasText("Lección 1") and hasAnySibling(hasText("Estudiada")), useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)

        assertEquals("the title's lines", 1, results.first().lineCount)
    }

    private companion object {
        const val READING_LINE: String = "Estamos leyendo tus lecciones…"
        const val REVEAL_MARGIN_MILLIS: Long = 50
    }
}
