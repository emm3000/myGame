package com.emm.mygame.feature.lessons

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.emm.mygame.core.designsystem.control.GO_OUTLINED_PILL
import com.emm.mygame.core.designsystem.frame.HAIRLINE
import com.emm.mygame.core.designsystem.navigation.NAV_ROW_CHEVRON
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.PathCounts
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.uitesting.textStyleOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SPACING_TOLERANCE_DP: Float = 0.5f

@RunWith(RobolectricTestRunner::class)
class LessonsLookTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonsIntent> = mutableListOf()

    private val thirdLesson: LessonId = LessonId("lesson-3")

    private val openFirst: LessonsUiState.LessonCard = LessonsUiState.LessonCard(
        lesson = firstLesson,
        number = 1,
        theme = "A day at work",
        wordCount = 5,
        path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
        isStudied = false,
    )

    private val openSecond: LessonsUiState.LessonCard =
        openFirst.copy(lesson = secondLesson, number = 2, theme = "Messages to the team")

    private val openThird: LessonsUiState.LessonCard =
        openFirst.copy(lesson = thirdLesson, number = 3, theme = "A call with a client")

    private val studiedFirst: LessonsUiState.LessonCard = openFirst.copy(isStudied = true)

    private val idleLessons: LessonsUiState.Content = LessonsUiState.Content(
        lessons = listOf(openFirst, openSecond, openThird),
        texts = emptyList(),
        start = LessonsUiState.LessonRequestStatus.Idle,
        bandLines = emptyList(),
        reviews = LessonsUiState.ReviewsLine.NoneDue(nextReview = null),
    )

    private val shownFourth: LessonId = LessonId("lesson-4")

    private val everyUnstudiedRow: LessonsUiState.Content = idleLessons.copy(
        lessons = listOf(openFirst, openSecond, openThird, openFirst.copy(lesson = shownFourth, number = 4)),
        selected = shownFourth,
    )

    private fun chevronOf(title: String): SemanticsMatcher =
        hasTestTag(NAV_ROW_CHEVRON) and hasAnyAncestor(hasTestTag(LESSON_ROW) and hasAnyDescendant(hasText(title)))

    private val theCard: SemanticsMatcher = hasTestTag(SHOWN_LESSON_CARD)

    private val inTheCard: SemanticsMatcher = hasAnyAncestor(theCard)

    @Test
    fun `puts the next lesson's study button inside its card`() {
        show(idleLessons)

        composeRule.onNode(hasText("Lección 1") and inTheCard).assertExists()
        composeRule
            .onNode(hasTestTag(GO_OUTLINED_PILL) and hasText("Estudiar la lección 1") and inTheCard)
            .assertExists()
    }

    @Test
    fun `sets the lesson in display and its theme in reading on the card's ink`() {
        val (ink: Color, muted: Color) = showCardInks(idleLessons.copy(lessons = listOf(openFirst)))

        assertEquals(40.sp, textStyleOf(composeRule, "Lección 1").fontSize)
        assertEquals(ink, textStyleOf(composeRule, "Lección 1").color)
        assertEquals(20.sp, textStyleOf(composeRule, "A day at work").fontSize)
        assertEquals(muted, textStyleOf(composeRule, "5 palabras").color)
    }

    @Test
    fun `ends each of the other lessons' rows on a hairline`() {
        show(idleLessons)

        composeRule.onNodeWithText("Lección 2").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lección 3").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag(HAIRLINE, useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `draws every unstudied lesson's row as a door`() {
        show(everyUnstudiedRow)

        listOf("Lección 1", "Lección 2", "Lección 3").forEach { title: String ->
            composeRule.onNode(chevronOf(title), useUnmergedTree = true).assertExists()
        }
    }

    @Test
    fun `draws no chevron on a studied row`() {
        show(idleLessons.copy(lessons = listOf(studiedFirst, openSecond, openThird)))

        composeRule.onNode(chevronOf("Lección 1"), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `selects a lesson from its row`() {
        show(idleLessons)

        composeRule.onNodeWithText("Lección 2").performScrollTo().performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.LessonSelected(secondLesson)), intents)
    }

    @Test
    fun `keeps a studied row plain`() {
        show(idleLessons.copy(lessons = listOf(studiedFirst, openSecond)))

        composeRule.onNode(hasText("Lección 1") and hasClickAction()).assertDoesNotExist()
        composeRule.onNodeWithText("Estudiada").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `gives a selected row the card`() {
        show(idleLessons.copy(selected = thirdLesson))

        composeRule.onNode(hasText("Lección 3") and inTheCard).assertExists()
    }

    @Test
    fun `gives a selected row the pill`() {
        show(idleLessons.copy(selected = thirdLesson))

        composeRule.onNode(hasTestTag(GO_OUTLINED_PILL) and hasText("Estudiar la lección 3")).assertExists()
    }

    @Test
    fun `moves the lesson the card left down to the rows`() {
        show(idleLessons.copy(selected = thirdLesson))

        composeRule.onNodeWithText("Lección 1").performScrollTo().performClick()

        assertEquals(listOf<LessonsIntent>(LessonsIntent.LessonSelected(firstLesson)), intents)
    }

    @Test
    fun `brings the card back into view on a selection`() {
        val bandedLessons: LessonsUiState.Content = idleLessons.copy(
            bandLines = listOf(LearnerSnapshot.BandLine(PlacementBand.First, count = 12, total = 875)),
        )
        var state: LessonsUiState by mutableStateOf(bandedLessons)
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(
                    state = state,
                    onIntent = { },
                    onLessonOpen = { },
                    onTextOpen = {},
                    onReviewsOpen = {},
                )
            }
        }
        composeRule.onNodeWithText(BAND_LINE).performScrollTo()

        state = bandedLessons.copy(selected = thirdLesson)

        composeRule.onNode(hasText("Lección 3") and inTheCard).assertIsDisplayed()
    }

    @Test
    fun `draws a refused start right under the study button it refused`() {
        show(
            idleLessons.copy(
                selected = secondLesson,
                start = LessonsUiState.LessonRequestStatus.Refused(
                    secondLesson,
                    LessonsUiState.StartRefusal.LessonAlreadyStudied,
                ),
            ),
        )

        val buttonBottom: Dp = composeRule.onNodeWithText("Estudiar la lección 2")
            .getUnclippedBoundsInRoot().bottom
        val refusalTop: Dp = topOf("Ya estudiaste esa lección: sus palabras están en tu repaso.")
        assertEquals(MyGameSpacing.step2.value, (refusalTop - buttonBottom).value, SPACING_TOLERANCE_DP)
    }

    @Test
    fun `sets Learn's title in the headline style`() {
        show(idleLessons)

        assertEquals(MyGameTypography.headline.fontSize, textStyleOf(composeRule, "Aprender").fontSize)
    }

    private fun showCardInks(state: LessonsUiState): Pair<Color, Color> {
        var inks: Pair<Color, Color> = Color.Unspecified to Color.Unspecified
        composeRule.setContent {
            MyGameTheme {
                inks = MyGameTheme.colors.ink to MyGameTheme.colors.inkMuted
                LessonsScreen(
                    state = state,
                    onIntent = { },
                    onLessonOpen = { },
                    onTextOpen = {},
                    onReviewsOpen = {},
                )
            }
        }
        composeRule.waitForIdle()
        return inks
    }

    private fun topOf(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun show(state: LessonsUiState) {
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(
                    state = state,
                    onIntent = { intent: LessonsIntent -> intents += intent },
                    onLessonOpen = {},
                    onTextOpen = {},
                    onReviewsOpen = {},
                )
            }
        }
    }

    private companion object {
        const val BAND_LINE: String = "Banda 1: 12 de 875 palabras estudiadas"
    }
}
