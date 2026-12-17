package com.emm.mygame.feature.lessons

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import com.emm.mygame.core.designsystem.frame.SKELETON_BLOCK
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import com.emm.mygame.feature.lessons.words.LessonVisit
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonsIntent> = mutableListOf()

    private val idleLessons: LessonsUiState.Content =
        lessonsContentOf(learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson))))

    private val lessonOpens: MutableList<LessonVisit.OfLesson> = mutableListOf()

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
                    onLessonOpen = { visit: LessonVisit.OfLesson -> lessonOpens += visit },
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
    fun `draws a refused start right under the study button it refused`() {
        show(refusedStart(LessonsUiState.StartRefusal.LessonAlreadyStudied))

        val buttonBottom: Dp =
            composeRule.onNodeWithText("Estudiar la lección 1").getUnclippedBoundsInRoot().bottom
        val refusalTop: Dp = composeRule
            .onNodeWithText("Ya estudiaste esa lección: sus palabras están en tu repaso.")
            .getUnclippedBoundsInRoot().top

        assertEquals(MyGameSpacing.step2.value, (refusalTop - buttonBottom).value, SPACING_TOLERANCE_DP)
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
                start = LessonsUiState.LessonRequestStatus.Unreachable(secondLesson),
            ),
        )

        composeRule
            .onAllNodesWithText("No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.")
            .assertCountEquals(0)
    }

    private companion object {
        const val READING_LINE: String = "Estamos leyendo tus lecciones…"
        const val REVEAL_MARGIN_MILLIS: Long = 50
        const val SPACING_TOLERANCE_DP: Float = 0.5f
    }
}
