package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.placement.ChoiceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h891dp")
class ReviewScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `gives the recall field its label for TalkBack`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Answering))

        composeRule.onNode(hasSetTextAction() and hasContentDescription("Tu respuesta en inglés")).assertExists()
    }

    @Test
    fun `caps the recall field at the 100 characters the api accepts`() {
        val intents: MutableList<ReviewIntent> = mutableListOf()
        draw(
            recalling(step = ReviewUiState.ReviewStep.Answering),
            onIntent = { intent: ReviewIntent -> intents += intent },
        )

        composeRule.onNode(hasSetTextAction()).performTextInput("a".repeat(101))

        assertEquals(listOf<ReviewIntent>(ReviewIntent.AnswerChanged("a".repeat(100))), intents)
    }

    @Test
    fun `keeps the space typed between the words of a unit`() {
        val intents: MutableList<ReviewIntent> = mutableListOf()
        draw(
            recalling(step = ReviewUiState.ReviewStep.Answering),
            onIntent = { intent: ReviewIntent -> intents += intent },
        )

        composeRule.onNode(hasSetTextAction()).performTextInput("come back")

        assertEquals(listOf<ReviewIntent>(ReviewIntent.AnswerChanged("come back")), intents)
    }

    @Test
    fun `blocks comprobar while the recall field is empty`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Answering))

        composeRule.onNode(wayOn("Comprobar") and hasStateDescription("Escribe tu respuesta para comprobarla."))
            .assertExists()
    }

    @Test
    fun `offers comprobar once the recall field holds an answer`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Answering, typed = "home"))

        composeRule.onNode(wayOn("Comprobar") and hasStateDescription("Escribe tu respuesta para comprobarla."))
            .assertDoesNotExist()
    }

    @Test
    fun `reads a hint of one letter in the singular`() {
        val oneLetter: ReviewHint = ReviewHint(words = listOf(ReviewHintWord(firstLetter = "a", letterCount = 1)))
        draw(recalling(step = ReviewUiState.ReviewStep.Answering, hint = oneLetter))

        composeRule.onNodeWithText("Empieza por «a» y tiene 1 letra.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `draws one hint line per word`() {
        val giveUp: ReviewHint = ReviewHint(
            words = listOf(
                ReviewHintWord(firstLetter = "g", letterCount = 4),
                ReviewHintWord(firstLetter = "u", letterCount = 2),
            ),
        )
        draw(recalling(step = ReviewUiState.ReviewStep.Answering, hint = giveUp))

        composeRule.onNodeWithText("Empieza por «g» y tiene 4 letras.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Empieza por «u» y tiene 2 letras.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `draws the typed form beside the correct one after a wrong recall`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Wrong(correct = "home"), typed = "house"))

        composeRule.onNodeWithText("Tu respuesta: house").assertIsDisplayed()
        composeRule.onNodeWithText("La correcta: home").assertIsDisplayed()
    }

    @Test
    fun `tells a wrong meaning it is not correct`() {
        draw(
            recognizing(chosen = ChoiceId("0a1b2c3d"))
                .copy(step = ReviewUiState.ReviewStep.Wrong(correct = "escuela")),
        )

        composeRule.onNodeWithText("No es correcto.").assertExists()
    }

    @Test
    fun `names the retained lesson and its words right above the way on`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Correct(retainedLesson = lessonThreeRetained), typed = "home"))

        val lineBottom: Dp = composeRule.onNode(hasText(LESSON_THREE_RETAINED) and inScroll, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
            .bottom
        val wayOnTop: Dp = composeRule.onNode(wayOn("Siguiente") and inScroll).getUnclippedBoundsInRoot().top
        assertTrue(lineBottom <= wayOnTop)
        assertTrue(wayOnTop - lineBottom <= MyGameSpacing.step4)
    }

    @Test
    fun `names this lesson when the retained lesson has no number`() {
        val unnumbered: ReviewUiState.RetainedLesson = lessonThreeRetained.copy(number = null)
        draw(recalling(step = ReviewUiState.ReviewStep.Correct(retainedLesson = unnumbered), typed = "home"))

        composeRule.onNodeWithText("Ya sabes todas las palabras de esta lección: home, school").assertIsDisplayed()
    }

    @Test
    fun `a right answer that retains no lesson draws no lesson line`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Correct(retainedLesson = null), typed = "home"))

        composeRule.onNode(hasText("Correcto.") and inScroll).assertExists()
        composeRule.onNodeWithText("Ya sabes", substring = true).assertDoesNotExist()
    }

    @Test
    fun `draws one way on, in the review's flow, while reviewing`() {
        draw(recognizing(chosen = null))

        composeRule.onAllNodes(hasTestTag(INK_PILL)).assertCountEquals(1)
        composeRule.onNode(hasTestTag(INK_PILL) and inScroll).assertExists()
    }

    @Test
    fun `a recognition with no choice keeps the button blocked with its reason`() {
        draw(recognizing(chosen = null))

        composeRule.onNode(
            wayOn("Comprobar") and hasStateDescription("Elige un significado para comprobar tu respuesta."),
        ).assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `a new card opens at the top of the review`() {
        val shown: MutableState<ReviewUiState> =
            mutableStateOf(recalling(step = ReviewUiState.ReviewStep.Wrong(correct = "home"), typed = "house"))
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(state = shown.value, onIntent = {}, navigation = nowhere)
            }
        }
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        composeRule.onNode(hasText("Repaso")).assertIsNotDisplayed()

        shown.value = recognizing(chosen = null)

        composeRule.onNode(hasText("Repaso")).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `a returning word opens at the top of the review`() {
        val missed: ReviewUiState.Reviewing =
            recalling(step = ReviewUiState.ReviewStep.Wrong(correct = "home"), typed = "house")
        val shown: MutableState<ReviewUiState> = mutableStateOf(missed)
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(state = shown.value, onIntent = {}, navigation = nowhere)
            }
        }
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        composeRule.onNode(hasText("Repaso")).assertIsNotDisplayed()

        shown.value = recalling(step = ReviewUiState.ReviewStep.Answering).copy(walked = missed.walked + 1)

        composeRule.onNode(hasText("Repaso")).assertIsDisplayed()
    }

    @Test
    fun `the recall field's done action sends the step`() {
        val intents: MutableList<ReviewIntent> = mutableListOf()
        draw(
            recalling(step = ReviewUiState.ReviewStep.Wrong(correct = "home"), typed = "house"),
            onIntent = { intent: ReviewIntent -> intents += intent },
        )

        composeRule.onNode(hasContentDescription("Tu respuesta en inglés")).performImeAction()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.NextTapped), intents)
    }

    @Test
    fun `reads comprobando while the answer is on its way`() {
        draw(recalling(step = ReviewUiState.ReviewStep.Checking))

        composeRule.onNode(wayOn("Comprobando…")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `sends the choice the player taps`() {
        val intents: MutableList<ReviewIntent> = mutableListOf()
        draw(recognizing(chosen = null), onIntent = { intent: ReviewIntent -> intents += intent })

        composeRule.onNodeWithText("escuela").performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ChoiceChosen(ChoiceId("4e5f6a7b"))), intents)
    }

    @Test
    fun `retries a failed read from its banner`() {
        val intents: MutableList<ReviewIntent> = mutableListOf()
        draw(ReviewUiState.Failed, onIntent = { intent: ReviewIntent -> intents += intent })

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.RetryTapped), intents)
    }

    private fun recognizing(chosen: ChoiceId?): ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 5,
        card = ReviewUiState.ReviewCard.Recognition(
            wordId = schoolRecognition.wordId,
            word = schoolRecognition.word,
            frame = schoolRecognition.frame,
            choices = schoolRecognition.choices,
            chosen = chosen,
            openSpan = null,
            isShown = true,
            listen = quietListen,
        ),
        step = ReviewUiState.ReviewStep.Answering,
        isDealtFromStack = false,
    )

    private fun recalling(
        step: ReviewUiState.ReviewStep,
        typed: String = "",
        hint: ReviewHint? = null,
    ): ReviewUiState.Reviewing = ReviewUiState.Reviewing(
        walked = 0,
        dueCount = 1,
        card = ReviewUiState.ReviewCard.Recall(
            wordId = homeRecall.wordId,
            gloss = homeRecall.gloss,
            gappedFrame = homeRecall.gappedFrame,
            typed = typed,
            hint = hint,
            openSpan = null,
            listen = quietListen,
        ),
        step = step,
        isDealtFromStack = false,
    )

    private fun draw(state: ReviewUiState, onIntent: (ReviewIntent) -> Unit = {}) {
        composeRule.setContent {
            MyGameTheme {
                ReviewScreen(state = state, onIntent = onIntent, navigation = nowhere)
            }
        }
    }

    private companion object {
        const val LESSON_THREE_RETAINED: String = "Ya sabes todas las palabras de la lección 3: home, school"

        val lessonThreeRetained: ReviewUiState.RetainedLesson =
            ReviewUiState.RetainedLesson(number = 3, words = listOf("home", "school"))
    }
}
