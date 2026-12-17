package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.ui.test.assertIsDisplayed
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
import com.emm.mygame.feature.learning.reviews.nowhere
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

    private val sameSentence: ReviewUiState.ReviewStep =
        ReviewUiState.ReviewStep.Correct(retainedLesson = null, frame = WHOLE_FRAME)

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
    fun `a same sentence's verdict offers Listen`() {
        draw(writing(step = sameSentence))

        composeRule.onNode(hasText(LISTEN) and isButton).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ListenTapped), intents)
    }

    @Test
    fun `a same sentence's verdict draws the whole frame under its label`() {
        draw(writing(step = sameSentence))

        composeRule.onNode(hasText("La frase") and hasText(WHOLE_FRAME)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a same sentence's frame is off the page while it is checked`() {
        draw(writing(step = ReviewUiState.ReviewStep.Checking))

        composeRule.onNode(hasText(WHOLE_FRAME)).assertDoesNotExist()
        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    @Test
    fun `a phone with no voice draws a same sentence's frame with Listen blocked by its reason`() {
        draw(writing(step = sameSentence, listen = mutedListen))

        composeRule.onNode(hasText(WHOLE_FRAME)).assertExists()
        composeRule.onNode(hasText(LISTEN) and hasStateDescription(NO_VOICE)).assertExists()
    }

    @Test
    fun `a same sentence's verdict with no frame offers no Listen`() {
        draw(writing(step = rightAnswer))

        composeRule.onNodeWithText("Correcto.").assertExists()
        composeRule.onNodeWithText("La frase").assertDoesNotExist()
        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    @Test
    fun `a recall's verdict offers no Listen`() {
        val recalled: ReviewUiState.ReviewCard = reviewCardOf(homeRecall, quietListen)
        draw(recallingSentence(stage = comparedStage, step = rightAnswer).copy(card = recalled))

        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    private fun writing(
        step: ReviewUiState.ReviewStep,
        listen: ReviewUiState.ListenState = quietListen,
    ): ReviewUiState.Reviewing = recallingSentence(
        stage = ReviewUiState.SentenceStage.Writing,
        typed = "when do you go home",
        step = step,
        listen = listen,
    )

    private fun draw(state: ReviewUiState) {
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(
                    state = state,
                    onIntent = { intent: ReviewIntent -> intents += intent },
                    navigation = nowhere,
                )
            }
        }
    }

    private companion object {
        const val LISTEN: String = "Escuchar"

        const val WHOLE_FRAME: String = "When do you go home?"
    }
}
