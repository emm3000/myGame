package com.emm.mygame.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.LessonId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TodayScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `Today draws one filled go, the first card's, at each next step`() {
        val shown: MutableState<TodayUiState> = mutableStateOf(contentWith())
        show(shown)

        val filled: List<Int> = firstCards.map { first: TodayUiState.FirstCard ->
            shown.value = contentWith(first = first)
            composeRule.waitForIdle()
            composeRule.onAllNodesWithTag(INK_PILL).fetchSemanticsNodes().size
        }

        assertEquals(listOf(1, 1, 0), filled)
    }

    @Test
    fun `a lesson that left the list is refused inside the first card`() {
        show(contentWith(start = TodayUiState.LessonStart.LessonNotFound))

        composeRule.onNodeWithText(LESSON_NOT_FOUND).assertIsDisplayed()
    }

    @Test
    fun `a lesson already studied is refused inside the first card`() {
        show(contentWith(start = TodayUiState.LessonStart.LessonAlreadyStudied))

        composeRule.onNodeWithText(LESSON_ALREADY_STUDIED).assertIsDisplayed()
    }

    @Test
    fun `the placement's offer is drawn on Today`() {
        show(contentWith()) {
            MyGameText(text = PLACEMENT_OFFER, style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        }

        composeRule.onNodeWithText(PLACEMENT_OFFER).performScrollTo().assertIsDisplayed()
    }

    private fun show(state: TodayUiState, placement: @Composable () -> Unit = {}) {
        show(mutableStateOf(state), placement)
    }

    private fun show(shown: MutableState<TodayUiState>, placement: @Composable () -> Unit = {}) {
        composeRule.setContent {
            MyGameTheme {
                TodayScreen(
                    state = shown.value,
                    onIntent = {},
                    navigation = navigation,
                    placement = placement,
                )
            }
        }
    }

    private fun contentWith(
        first: TodayUiState.FirstCard = TodayUiState.FirstCard.Study(firstLesson, number = 1),
        start: TodayUiState.LessonStart = TodayUiState.LessonStart.Idle,
    ): TodayUiState.Content = TodayUiState.Content(
        eyebrow = TodayUiState.Eyebrow.StartHere,
        first = first,
        start = start,
        keepGoing = null,
    )

    private companion object {
        const val PLACEMENT_OFFER: String = "Placement offer"
        const val LESSON_NOT_FOUND: String = "Esa lección ya no está en tu lista."
        const val LESSON_ALREADY_STUDIED: String = "Ya estudiaste esa lección: sus palabras están en tu repaso."

        val firstLesson: LessonId = LessonId("lesson-1")

        val firstCards: List<TodayUiState.FirstCard> = listOf(
            TodayUiState.FirstCard.Study(firstLesson, number = 1),
            TodayUiState.FirstCard.Reviews(count = 4, readFirst = null),
            TodayUiState.FirstCard.CaughtUp(nextReview = null),
        )

        val navigation: TodayNavigation = TodayNavigation(
            onLessonOpen = {},
            onReviewsOpen = {},
            onTextOpen = {},
            onRecordSettingsOpen = {},
        )
    }
}
