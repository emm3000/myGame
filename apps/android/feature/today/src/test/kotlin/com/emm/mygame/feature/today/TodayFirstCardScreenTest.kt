package com.emm.mygame.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.frame.BLOCK_HUE
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.uitesting.textStyleOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TodayFirstCardScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val peach: SemanticsMatcher = SemanticsMatcher.expectValue(BLOCK_HUE, MyGameBlockHue.Peach)

    @Test
    fun `the caught-up first card is an achievement`() {
        show(contentWith(first = caughtUp))

        composeRule.onNode(peach and hasAnyDescendant(hasText(NO_REVIEWS_DUE))).assertExists()
    }

    @Test
    fun `the caught-up first card draws its line in on-block in the dark theme`() {
        var onBlock: Color = Color.Unspecified
        show(contentWith(first = caughtUp), isDark = true) { onBlock = MyGameTheme.colors.onBlock }

        assertEquals(onBlock, textStyleOf(composeRule, NO_REVIEWS_DUE).color)
    }

    @Test
    fun `any other first card is paper, not a block`() {
        show(contentWith(first = TodayUiState.FirstCard.Study(LessonId("lesson-1"), number = 1)))

        composeRule.onNode(peach).assertDoesNotExist()
    }

    private fun show(state: TodayUiState, isDark: Boolean = false, onTheme: @Composable () -> Unit = {}) {
        composeRule.setContent {
            MyGameTheme(darkTheme = isDark) {
                onTheme()
                TodayScreen(
                    state = state,
                    onIntent = {},
                    navigation = TodayNavigation(
                        onLessonOpen = {},
                        onReviewsOpen = {},
                        onTextOpen = {},
                        onRecordSettingsOpen = {},
                    ),
                )
            }
        }
    }

    private fun contentWith(first: TodayUiState.FirstCard): TodayUiState.Content = TodayUiState.Content(
        eyebrow = TodayUiState.Eyebrow.WhatIsNext,
        first = first,
        start = TodayUiState.LessonStart.Idle,
        keepGoing = null,
    )

    private companion object {
        const val NO_REVIEWS_DUE: String = "No tienes repasos pendientes ahora."

        val caughtUp: TodayUiState.FirstCard = TodayUiState.FirstCard.CaughtUp(nextReview = null)
    }
}
