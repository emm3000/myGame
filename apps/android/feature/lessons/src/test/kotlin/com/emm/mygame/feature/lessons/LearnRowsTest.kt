package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.overview.PathCounts
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LearnRowsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val readyLesson: LessonsUiState.LessonCard = LessonsUiState.LessonCard(
        lesson = firstLesson,
        number = 1,
        theme = "A day at work",
        wordCount = 5,
        path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
        isStudied = false,
    )

    private val idleLessons: LessonsUiState.Content = LessonsUiState.Content(
        lessons = listOf(readyLesson),
        texts = emptyList(),
        start = LessonsUiState.LessonRequestStatus.Idle,
        bandLines = emptyList(),
        reviews = LessonsUiState.ReviewsLine.NoneDue(nextReview = null),
    )

    private fun show(state: LessonsUiState, placement: @Composable () -> Unit = {}) {
        composeRule.setContent {
            MyGameTheme {
                LessonsScreen(
                    state = state,
                    onIntent = {},
                    onLessonOpen = {},
                    onTextOpen = {},
                    onReviewsOpen = {},
                    placement = placement,
                )
            }
        }
    }

    @Test
    fun `Learn draws no building level and no building work`() {
        show(idleLessons)

        composeRule.onNodeWithText("Aprender").assertIsDisplayed()
        composeRule.onAllNodesWithText("Nivel", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Obra", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun `the placement's offer is a row of Learn while the server offers it`() {
        show(idleLessons) {
            MyGameText(text = PLACEMENT_OFFER, style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        }

        composeRule.onNodeWithText(PLACEMENT_OFFER).performScrollTo().assertIsDisplayed()
    }

    private companion object {
        const val PLACEMENT_OFFER: String = "Placement offer"
    }
}
