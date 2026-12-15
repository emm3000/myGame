package com.emm.mygame.feature.school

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

    private val readyLesson: SchoolUiState.LessonCard = SchoolUiState.LessonCard(
        lesson = firstLesson,
        number = 1,
        theme = "A day at work",
        wordCount = 5,
        path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
        isStudied = false,
    )

    private val idleSchool: SchoolUiState.Content = SchoolUiState.Content(
        lessons = listOf(readyLesson),
        texts = emptyList(),
        start = SchoolUiState.LessonRequestStatus.Idle,
        bandLines = emptyList(),
        reviews = SchoolUiState.ReviewsLine.NoneDue(nextReview = null),
    )

    private fun show(state: SchoolUiState, placement: @Composable () -> Unit = {}) {
        composeRule.setContent {
            MyGameTheme {
                SchoolScreen(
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
        show(idleSchool)

        composeRule.onNodeWithText("Aprender").assertIsDisplayed()
        composeRule.onAllNodesWithText("Nivel", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Obra", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun `the placement's offer is a row of Learn while the server offers it`() {
        show(idleSchool) {
            MyGameText(text = PLACEMENT_OFFER, style = MyGameTypography.body, color = MyGameTheme.colors.ink)
        }

        composeRule.onNodeWithText(PLACEMENT_OFFER).performScrollTo().assertIsDisplayed()
    }

    private companion object {
        const val PLACEMENT_OFFER: String = "Placement offer"
    }
}
