package com.emm.mygame.feature.learning.reviews

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.feature.learning.reviews.sentence.recallingSentence
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReviewRatedPromptTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val right: ReviewUiState.ReviewStep = ReviewUiState.ReviewStep.Correct(retainedLesson = null)

    private val refused: ReviewUiState.ReviewStep =
        ReviewUiState.ReviewStep.Refused(ReviewRefusal.Unrecognized)

    @Test
    fun `a right recall stops asking`() {
        draw(typedRecall(right))

        assertNotAsked(RECALL_PROMPT)
    }

    @Test
    fun `a missed recall stops asking`() {
        draw(typedRecall(ReviewUiState.ReviewStep.Wrong(correct = "home")))

        assertNotAsked(RECALL_PROMPT)
    }

    @Test
    fun `a near-miss keeps asking for the word`() {
        draw(typedRecall(ReviewUiState.ReviewStep.NearMiss))

        assertAsked(RECALL_PROMPT)
    }

    @Test
    fun `a refused recall keeps asking for the word`() {
        draw(typedRecall(refused))

        assertAsked(RECALL_PROMPT)
    }

    @Test
    fun `a recall whose answer was cut keeps asking for the word`() {
        draw(typedRecall(ReviewUiState.ReviewStep.Unreachable))

        assertAsked(RECALL_PROMPT)
    }

    @Test
    fun `a same sentence stops asking`() {
        draw(writtenSentence(right))

        assertNotAsked(SENTENCE_PROMPT)
    }

    @Test
    fun `a refused sentence keeps asking for the sentence`() {
        draw(writtenSentence(refused))

        assertAsked(SENTENCE_PROMPT)
    }

    @Test
    fun `a sentence whose answer was cut keeps asking for the sentence`() {
        draw(writtenSentence(ReviewUiState.ReviewStep.Unreachable))

        assertAsked(SENTENCE_PROMPT)
    }

    @Test
    fun `a right recognition stops asking`() {
        draw(chosenRecognition(right, isShown = true))

        assertNotAsked(RECOGNITION_PROMPT)
    }

    @Test
    fun `a missed recognition stops asking`() {
        draw(chosenRecognition(ReviewUiState.ReviewStep.Wrong(correct = "escuela"), isShown = true))

        assertNotAsked(RECOGNITION_PROMPT)
    }

    @Test
    fun `a rated recognition heard first asks no question it had not asked before`() {
        draw(chosenRecognition(right, isShown = false))

        assertNotAsked(RECOGNITION_PROMPT)
    }

    @Test
    fun `a refused recognition keeps asking for the meaning`() {
        draw(chosenRecognition(refused, isShown = true))

        assertAsked(RECOGNITION_PROMPT)
    }

    @Test
    fun `a recognition whose answer was cut keeps asking for the meaning`() {
        draw(chosenRecognition(ReviewUiState.ReviewStep.Unreachable, isShown = true))

        assertAsked(RECOGNITION_PROMPT)
    }

    private fun typedRecall(step: ReviewUiState.ReviewStep): ReviewUiState.Reviewing = dealtSchool.copy(
        card = (reviewCardOf(homeRecall, quietListen) as ReviewUiState.ReviewCard.Recall).copy(typed = "house"),
        step = step,
        isDealtFromStack = false,
    )

    private fun writtenSentence(step: ReviewUiState.ReviewStep): ReviewUiState.Reviewing = recallingSentence(
        stage = ReviewUiState.SentenceStage.Writing,
        typed = "When do you go home?",
        step = step,
    )

    private fun chosenRecognition(step: ReviewUiState.ReviewStep, isShown: Boolean): ReviewUiState.Reviewing =
        dealtSchool.copy(
            card = (reviewCardOf(schoolRecognition, quietListen) as ReviewUiState.ReviewCard.Recognition)
                .copy(chosen = ChoiceId("0a1b2c3d"), isShown = isShown),
            step = step,
            isDealtFromStack = false,
        )

    private fun assertAsked(prompt: String) {
        composeRule.onNode(hasText(prompt)).assertExists()
    }

    private fun assertNotAsked(prompt: String) {
        composeRule.onNode(hasText(prompt)).assertDoesNotExist()
    }

    private fun draw(state: ReviewUiState) {
        composeRule.setContent {
            MyGameTheme { ReviewScreen(state = state, onIntent = {}, navigation = nowhere) }
        }
    }

    private companion object {
        const val RECALL_PROMPT: String = "¿Cómo se dice en inglés?"

        const val RECOGNITION_PROMPT: String = "¿Qué significa?"

        const val SENTENCE_PROMPT: String =
            "Di la frase entera en voz alta, con la palabra que faltaba. Luego escríbela."
    }
}
