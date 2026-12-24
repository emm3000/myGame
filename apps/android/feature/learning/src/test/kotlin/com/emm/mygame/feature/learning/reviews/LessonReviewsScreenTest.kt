package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonReviewsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var closeCount: Int = 0

    private val lessonOne: DealtReviews = DealtReviews.OfLesson(LessonId("lesson-1"))

    private val halfReviewed: ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 1,
        dueCount = 1,
        card = reviewCardOf(homeRecall, quietListen),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )

    private val ended: ReviewUiState.NothingDue =
        ReviewUiState.NothingDue(
            dueAt = firstReadAt + 9.minutes,
            isReviewDue = false,
            sitting = null,
            wayOn = ReviewUiState.EndWayOn.Home,
            isTalkOffered = false,
        )

    private val anyProgress: SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    private fun draw(state: ReviewUiState, dealt: DealtReviews = lessonOne) {
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(
                    state = state,
                    onIntent = {},
                    navigation = nowhere.copy(onClose = { closeCount += 1 }),
                    dealt = dealt,
                )
            }
        }
    }

    @Test
    fun `a lesson's reviews fill the third part of its bar, the one progress drawn`() {
        draw(halfReviewed)

        composeRule.onAllNodes(anyProgress).assertCountEquals(1)
        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, thirdPartHalfDone))
            .assertExists()
    }

    @Test
    fun `the close button leaves a lesson's reviews`() {
        draw(halfReviewed)

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(1, closeCount)
    }

    @Test
    fun `a lesson's reviews end with no claim about other lessons`() {
        draw(ended)

        composeRule.onNodeWithText("No tienes nada que repasar ahora en esta lección.").assertExists()
        composeRule.onNodeWithText("No tienes nada que repasar ahora.").assertDoesNotExist()
    }

    @Test
    fun `the general reviews draw no close button`() {
        draw(halfReviewed, dealt = DealtReviews.AllDue)

        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }

    private companion object {
        val thirdPartHalfDone: ProgressBarRangeInfo = ProgressBarRangeInfo(2.5f / 3, 0f..1f)
    }
}
