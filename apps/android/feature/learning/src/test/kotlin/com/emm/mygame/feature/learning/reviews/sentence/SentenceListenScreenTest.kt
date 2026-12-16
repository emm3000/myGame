package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.feature.learning.reviews.NO_VOICE
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.isButton
import com.emm.mygame.feature.learning.reviews.quietListen
import com.emm.mygame.feature.learning.reviews.reviewCardOf
import com.emm.mygame.feature.learning.reviews.waitPastADoubleTap
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SentenceListenScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReviewIntent> = mutableListOf()

    private val mutedListen: ReviewUiState.ListenState = quietListen.copy(canListen = false)

    private val rightAnswer: ReviewUiState.ReviewStep = ReviewUiState.ReviewStep.Correct(retainedLesson = null)

    @Test
    fun `a comparison offers Listen as a named button`() {
        draw(recallingSentence(stage = comparedStage))

        composeRule.onNode(hasText(LISTEN) and isButton).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ListenTapped), intents)
    }

    @Test
    fun `Listen at a comparison reads Stop while the voice sounds`() {
        draw(recallingSentence(stage = comparedStage, listen = quietListen.copy(isSounding = true)))

        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
        composeRule.onNodeWithText("Detener").assertExists()
    }

    @Test
    fun `a close sentence's verdict keeps Listen`() {
        draw(recallingSentence(stage = comparedStage, step = ReviewUiState.ReviewStep.Close))

        composeRule.onNode(hasText(LISTEN) and isButton).assertExists()
    }

    @Test
    fun `a missed word's verdict keeps Listen`() {
        draw(recallingSentence(stage = comparedStage, step = ReviewUiState.ReviewStep.Wrong(correct = "home")))

        composeRule.onNode(hasText(LISTEN) and isButton).assertExists()
    }

    @Test
    fun `a phone with no voice blocks Listen at a comparison with its reason`() {
        draw(recallingSentence(stage = comparedStage, listen = mutedListen))

        composeRule.onNode(hasText(LISTEN) and hasStateDescription(NO_VOICE)).assertExists()
    }

    @Test
    fun `a phone with no voice leaves the grade to be tapped`() {
        draw(recallingSentence(stage = comparedStage, listen = mutedListen))

        composeRule.waitPastADoubleTap()
        composeRule.onNodeWithText("Tenía la palabra").performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.GradeTapped(SentenceGrade.Close)), intents)
    }

    @Test
    fun `a sentence offers no Listen while it is read`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Reading))

        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    @Test
    fun `a sentence offers no Listen while it is typed`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = TYPED_SENTENCE))

        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    @Test
    fun `a same sentence's verdict offers no Listen`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = TYPED_SENTENCE, step = rightAnswer))

        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    @Test
    fun `a recall's verdict offers no Listen`() {
        val recalled: ReviewUiState.ReviewCard = reviewCardOf(homeRecall, quietListen)
        draw(recallingSentence(stage = comparedStage, step = rightAnswer).copy(card = recalled))

        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    private fun draw(state: ReviewUiState) {
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(
                    state = state,
                    onIntent = { intent: ReviewIntent -> intents += intent },
                    onDone = {},
                )
            }
        }
    }

    private companion object {
        const val LISTEN: String = "Escuchar"
    }
}
