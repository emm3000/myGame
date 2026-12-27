package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.ui.test.SemanticsMatcher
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

    private val rightRecall: ReviewUiState.ReviewStep =
        ReviewUiState.ReviewStep.Correct(retainedLesson = null, frame = RECALLED_FRAME)

    private val missedRecall: ReviewUiState.ReviewStep =
        ReviewUiState.ReviewStep.Wrong(correct = "home", frame = RECALLED_FRAME)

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
    fun `a right recall's verdict draws the whole frame in place of the gapped one`() {
        draw(recalled(step = rightRecall))

        composeRule.onNode(hasText("La frase") and hasText(RECALLED_FRAME)).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText(RECALL_GAP, substring = true)).assertDoesNotExist()
    }

    @Test
    fun `a missed recall's verdict draws the whole frame in place of the gapped one`() {
        draw(recalled(step = missedRecall))

        composeRule.onNode(hasText("La frase") and hasText(RECALLED_FRAME)).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText(RECALL_GAP, substring = true)).assertDoesNotExist()
    }

    @Test
    fun `a recall's verdict offers Listen`() {
        draw(recalled(step = rightRecall))

        composeRule.onNode(hasText(LISTEN) and isButton).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ListenTapped), intents)
    }

    @Test
    fun `Listen stands between a recall's frame and its typed word`() {
        draw(recalled(step = missedRecall))

        val drawnTops: List<Float> = listOf(
            hasText(RECALLED_FRAME),
            hasText(LISTEN) and isButton,
            hasText("house"),
            hasText("Siguiente"),
        ).map { matcher: SemanticsMatcher -> composeRule.onNode(matcher).fetchSemanticsNode().positionInRoot.y }

        assertEquals(drawnTops.sorted(), drawnTops)
    }

    @Test
    fun `a phone with no voice draws a recall's frame with Listen blocked by its reason`() {
        draw(recalled(step = rightRecall, listen = mutedListen))

        composeRule.onNode(hasText(RECALLED_FRAME)).assertExists()
        composeRule.onNode(hasText(LISTEN) and hasStateDescription(NO_VOICE)).assertExists()
    }

    @Test
    fun `a recall's verdict with no frame keeps the gapped one`() {
        draw(recalled(step = rightAnswer))

        composeRule.onNode(hasText(RECALL_GAP, substring = true)).assertExists()
        composeRule.onNodeWithText("La frase").assertDoesNotExist()
        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    @Test
    fun `a recall that slips once keeps its gap with no Listen`() {
        draw(recalled(step = ReviewUiState.ReviewStep.NearMiss))

        composeRule.onNode(hasText(RECALL_GAP, substring = true)).assertExists()
        composeRule.onNodeWithText(LISTEN).assertDoesNotExist()
    }

    private fun recalled(
        step: ReviewUiState.ReviewStep,
        listen: ReviewUiState.ListenState = quietListen,
    ): ReviewUiState.Reviewing {
        val recall: ReviewUiState.ReviewCard.Recall =
            reviewCardOf(homeRecall, listen) as ReviewUiState.ReviewCard.Recall
        return recallingSentence(stage = comparedStage, step = step).copy(card = recall.copy(typed = "house"))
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

        const val RECALLED_FRAME: String = "She goes home at six."

        const val RECALL_GAP: String = "She goes ___ at six."
    }
}
