package com.emm.mygame.feature.school

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class SchoolScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<SchoolIntent> = mutableListOf()

    private val readyLesson: SchoolUiState.LessonCard = SchoolUiState.LessonCard(
        lesson = firstLesson,
        number = 1,
        theme = "A day at work",
        wordCount = 5,
        path = SchoolUiState.PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
        isStudied = false,
    )

    private val secondCard: SchoolUiState.LessonCard =
        readyLesson.copy(lesson = secondLesson, number = 2, theme = "Messages to the team")

    private val idleSchool: SchoolUiState.Content = SchoolUiState.Content(
        lessons = listOf(readyLesson),
        texts = emptyList(),
        start = SchoolUiState.LessonRequestStatus.Idle,
        isHoldoutNoteShown = false,
        bandLines = emptyList(),
        reviews = SchoolUiState.ReviewsLine.NoneDue(nextReview = null),
    )

    private val lessonOpens: MutableList<LessonId> = mutableListOf()

    private fun showSlowRead() {
        show(SchoolUiState.Loading)
        composeRule.mainClock.advanceTimeBy(MyGameTransitions.REVEAL_MILLIS + REVEAL_MARGIN_MILLIS)
    }

    private fun drawnReadingLines(): Int =
        composeRule.onAllNodesWithText(READING_LINE, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun show(state: SchoolUiState) {
        composeRule.setContent {
            MyGameTheme {
                SchoolScreen(
                    state = state,
                    onIntent = { intent: SchoolIntent -> intents += intent },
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

    private fun refusedStart(refusal: SchoolUiState.StartRefusal): SchoolUiState.Content =
        idleSchool.copy(start = SchoolUiState.LessonRequestStatus.Refused(firstLesson, refusal))

    @Test
    fun `draws the holdout note once a band has started`() {
        show(idleSchool.copy(isHoldoutNoteShown = true))

        showing(HOLDOUT_NOTE)
    }

    @Test
    fun `draws no holdout note while no band has started`() {
        show(idleSchool)

        composeRule.onAllNodesWithText(HOLDOUT_NOTE).assertCountEquals(0)
    }

    @Test
    fun `draws the holdout note under the lessons`() {
        show(idleSchool.copy(lessons = listOf(readyLesson, secondCard), isHoldoutNoteShown = true))

        val lessonRow: SemanticsNode =
            composeRule.onNodeWithText("Messages to the team", substring = true).fetchSemanticsNode()
        val lessonsBottom: Float = lessonRow.positionInRoot.y + lessonRow.size.height
        val noteTop: Float = composeRule.onNodeWithText(HOLDOUT_NOTE).fetchSemanticsNode().positionInRoot.y

        assertTrue("note at $noteTop under the lessons ending at $lessonsBottom", noteTop > lessonsBottom)
    }

    @Test
    fun `draws the skeleton's blocks while a slow read loads`() {
        showSlowRead()

        composeRule.onAllNodesWithTag(SKELETON_BLOCK, useUnmergedTree = true).assertCountEquals(5)
    }

    @Test
    fun `draws the reading line once the read is slower than the reveal delay`() {
        composeRule.mainClock.autoAdvance = false
        show(SchoolUiState.Loading)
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
        show(SchoolUiState.Failed)

        composeRule
            .onNodeWithText("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
            .assertIsDisplayed()
    }

    @Test
    fun `offers a retry on a failed read`() {
        show(SchoolUiState.Failed)

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<SchoolIntent>(SchoolIntent.RetryTapped), intents)
    }

    @Test
    fun `draws lesson 1 with its theme`() {
        show(idleSchool)

        showing("Lección 1")
        showing("A day at work")
    }

    @Test
    fun `sums up a lesson with its words`() {
        show(idleSchool)

        showing("5 palabras")
    }

    @Test
    fun `counts one word in the singular`() {
        show(idleSchool.copy(lessons = listOf(readyLesson.copy(wordCount = 1))))

        showing("1 palabra")
    }

    @Test
    fun `draws the study pill on the first open lesson alone`() {
        show(idleSchool.copy(lessons = listOf(readyLesson, secondCard)))

        composeRule
            .onNodeWithTag(GO_OUTLINED_PILL)
            .assert(hasText("Estudiar la lección 1"))
    }

    @Test
    fun `starts a ready lesson from its button`() {
        show(idleSchool)

        composeRule.onNodeWithText("Estudiar la lección 1").performScrollTo().performClick()

        assertEquals(listOf<SchoolIntent>(SchoolIntent.StudyTapped(firstLesson)), intents)
    }

    @Test
    fun `announces a start while it waits`() {
        show(idleSchool.copy(start = SchoolUiState.LessonRequestStatus.Waiting))

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Enviando…"))
            .assertExists()
    }

    @Test
    fun `reads a lesson already studied`() {
        show(refusedStart(SchoolUiState.StartRefusal.LessonAlreadyStudied))

        showing("Ya estudiaste esa lección: sus palabras están en tu repaso.")
    }

    @Test
    fun `keeps an outage beside the lesson that asked`() {
        show(idleSchool.copy(start = SchoolUiState.LessonRequestStatus.Unreachable(firstLesson)))

        showing("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
    }

    @Test
    fun `keeps a refusal off the lesson that did not ask`() {
        show(
            idleSchool.copy(
                lessons = listOf(readyLesson, secondCard),
                start = SchoolUiState.LessonRequestStatus.Refused(
                    secondLesson,
                    SchoolUiState.StartRefusal.LessonAlreadyStudied,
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
            idleSchool.copy(
                lessons = listOf(readyLesson, secondCard),
                start = SchoolUiState.LessonRequestStatus.Unreachable(secondLesson),
            ),
        )

        composeRule
            .onAllNodesWithText("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
            .assertCountEquals(0)
    }

    @Test
    fun `marks a studied lesson and offers no button`() {
        show(idleSchool.copy(lessons = listOf(readyLesson.copy(isStudied = true))))

        showing("Estudiada")
        composeRule.onAllNodesWithText("Estudiar la lección 1", substring = true).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `a studied lesson's row at font scale 2 keeps its title on one line beside its status`() {
        show(idleSchool.copy(lessons = listOf(readyLesson.copy(isStudied = true))))

        val results: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNode(hasText("Lección 1") and hasAnySibling(hasText("Estudiada")), useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)

        assertEquals("the title's lines", 1, results.first().lineCount)
    }

    private companion object {
        const val READING_LINE: String = "Estamos leyendo tu pueblo…"
        const val HOLDOUT_NOTE: String =
            "1 de cada 10 palabras se aparta para dos pruebas posteriores y vuelve después de la última."
        const val REVEAL_MARGIN_MILLIS: Long = 50
    }
}
