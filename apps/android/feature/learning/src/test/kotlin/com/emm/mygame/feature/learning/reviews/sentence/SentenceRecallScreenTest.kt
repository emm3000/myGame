package com.emm.mygame.feature.learning.reviews.sentence

import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.RIGHT_ICON
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.WRONG_ICON
import com.emm.mygame.feature.learning.reviews.nowhere
import com.emm.mygame.feature.learning.reviews.waitPastADoubleTap
import com.emm.mygame.feature.learning.reviews.wayOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w411dp-h891dp")
class SentenceRecallScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<ReviewIntent> = mutableListOf()

    private val gappedFrame: SemanticsMatcher = hasText(GAPPED_FRAME, substring = true)

    private val spanishScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)

    private val noScaffold: CopyLanguage = CopyLanguage(ScaffoldLanguage.None, ChromePhase.English)

    private val missedSentence: ReviewUiState.Reviewing =
        recallingSentence(stage = comparedStage, step = ReviewUiState.ReviewStep.Wrong(correct = "home"))

    @Test
    fun `reads the gloss and the gapped frame with no field`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Reading))

        composeRule.onNode(hasText("casa", substring = true)).assertExists()
        composeRule.onNode(gappedFrame).assertExists()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        tap("Escribir la frase")
        assertEquals(listOf<ReviewIntent>(ReviewIntent.WriteTapped), intents)
    }

    @Test
    fun `takes the gapped frame off the screen and off TalkBack while the sentence is written`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))

        composeRule.onNode(hasText("casa", substring = true)).assertExists()
        composeRule.onNode(hasSetTextAction() and hasContentDescription("La frase entera en inglés")).assertExists()
        composeRule.onAllNodes(gappedFrame, useUnmergedTree = true).assertCountEquals(0)
        composeRule.onAllNodes(hasContentDescription(GAPPED_FRAME, substring = true), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `asks for the whole sentence aloud before it is written`() {
        val language: MutableState<CopyLanguage> = mutableStateOf(spanishScaffold)
        draw(mutableStateOf(recallingSentence(stage = ReviewUiState.SentenceStage.Writing)), language)

        shows("Di la frase entera en voz alta, con la palabra que faltaba. Luego escríbela.")

        composeRule.runOnIdle { language.value = noScaffold }

        shows("Say the whole sentence out loud, with the missing word in it. Then write it.")
    }

    @Test
    fun `takes the typed sentence at once, with no word about the voice`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))

        composeRule.onNode(hasSetTextAction()).performTextInput("When")

        assertEquals(listOf<ReviewIntent>(ReviewIntent.AnswerChanged("When")), intents)
    }

    @Test
    fun `goes back to read from the field`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = "When do"))

        tap("Volver a leer la frase")

        assertEquals(listOf<ReviewIntent>(ReviewIntent.ReadAgainTapped), intents)
    }

    @Test
    fun `asks the keyboard for no autocorrect and no capitalization on the sentence field`() {
        val automaticEdits: Int = InputType.TYPE_TEXT_FLAG_AUTO_CORRECT or
            InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
            InputType.TYPE_TEXT_FLAG_CAP_WORDS or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        val hostView: View = draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))
        composeRule.onNode(hasSetTextAction()).performClick()
        val keyboardRequest = EditorInfo()

        assertNotNull(composeRule.runOnIdle { hostView.onCreateInputConnection(keyboardRequest) })
        assertEquals(0, keyboardRequest.inputType and automaticEdits)
        assertEquals(
            InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            keyboardRequest.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE,
        )
    }

    @Test
    fun `asks the keyboard to leave the sentence field as typed, with no suggestion to tap`() {
        val leftAsTyped: Int = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        val hostView: View = draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))
        composeRule.onNode(hasSetTextAction()).performClick()
        val keyboardRequest = EditorInfo()

        composeRule.runOnIdle { hostView.onCreateInputConnection(keyboardRequest) }

        assertEquals(leftAsTyped, keyboardRequest.inputType)
    }

    @Test
    fun `caps the sentence field at the 100 characters the api accepts`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))

        composeRule.onNode(hasSetTextAction()).performTextInput("a".repeat(101))

        assertEquals(listOf<ReviewIntent>(ReviewIntent.AnswerChanged("a".repeat(100))), intents)
    }

    @Test
    fun `blocks the check while the sentence field is empty`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing))

        composeRule.onNode(wayOn("Comprobar") and hasStateDescription("Escribe tu respuesta para comprobarla."))
            .assertExists()
    }

    @Test
    fun `blocks the check while the sentence field holds only spaces`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = "   "))

        composeRule.onNode(wayOn("Comprobar") and hasStateDescription("Escribe tu respuesta para comprobarla."))
            .assertExists()
    }

    @Test
    fun `sends the written sentence from the way on`() {
        draw(recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = TYPED_SENTENCE))

        composeRule.onNode(wayOn("Comprobar")).performScrollTo().performClick()

        assertEquals(listOf<ReviewIntent>(ReviewIntent.CheckTapped), intents)
    }

    @Test
    fun `keeps the sentence field focused while a hint is asked`() {
        val writing: ReviewUiState.Reviewing =
            recallingSentence(stage = ReviewUiState.SentenceStage.Writing, typed = "When do")
        val shown: MutableState<ReviewUiState> = mutableStateOf(writing)
        draw(shown)
        composeRule.onNode(hasSetTextAction()).performClick()

        composeRule.runOnIdle { shown.value = writing.copy(step = ReviewUiState.ReviewStep.Hinting) }
        composeRule.runOnIdle { shown.value = writing }

        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `announces once that the sentence is not the same`() {
        draw(recallingSentence(stage = comparedStage))

        val announcesTheDifference: SemanticsMatcher = hasText("Tu frase no es igual.") and
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.onAllNodes(announcesTheDifference).assertCountEquals(1)
    }

    @Test
    fun `marks the missed and the extra words by a line and in words`() {
        draw(recallingSentence(stage = comparedStage))

        assertEquals(listOf("do"), marked("When do you go home?", TextDecoration.Underline))
        assertEquals(listOf("to"), marked(TYPED_SENTENCE, TextDecoration.LineThrough))
        composeRule.onNodeWithText("En la tuya falta: do").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("En la frase no está: to").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `marks no word by a color of its own`() {
        draw(recallingSentence(stage = comparedStage))

        val colored: List<AnnotatedString.Range<*>> =
            (spansOf("When do you go home?") + spansOf(TYPED_SENTENCE)).filter { span ->
                span.item.color != Color.Unspecified
            }
        assertEquals(emptyList<AnnotatedString.Range<*>>(), colored)
        assertEquals(
            listOf(FontWeight.Bold),
            spansOf("When do you go home?").mapNotNull { span -> span.item.fontWeight },
        )
    }

    @Test
    fun `offers the two grades of a comparison and no other way on`() {
        draw(recallingSentence(stage = comparedStage))

        composeRule.onNodeWithText("¿Tenías la palabra «home»?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(INK_PILL).assertDoesNotExist()
        composeRule.onNode(hasText("Pedir una pista")).assertDoesNotExist()
        composeRule.waitPastADoubleTap()
        tap("Tenía la palabra")
        tap("No tenía la palabra")
        assertEquals(
            listOf<ReviewIntent>(
                ReviewIntent.GradeTapped(SentenceGrade.Close),
                ReviewIntent.GradeTapped(SentenceGrade.Missed),
            ),
            intents,
        )
    }

    @Test
    fun `keeps the comparison in sight beside each verdict`() {
        val shown: MutableState<ReviewUiState> =
            mutableStateOf(recallingSentence(stage = comparedStage, step = ReviewUiState.ReviewStep.Close))
        draw(shown)

        composeRule.onNodeWithTag(RIGHT_ICON, useUnmergedTree = true).assertExists()
        shows("Casi. Tenías la palabra.")
        shows("En la tuya falta: do")

        val wrong = ReviewUiState.ReviewStep.Wrong(correct = "home")
        composeRule.runOnIdle { shown.value = recallingSentence(stage = comparedStage, step = wrong) }

        composeRule.onNodeWithTag(WRONG_ICON, useUnmergedTree = true).assertExists()
        shows("La correcta: home")
        shows("En la tuya falta: do")
        composeRule.onNode(hasText("Tu respuesta:", substring = true)).assertDoesNotExist()
        composeRule.onNode(wayOn("Siguiente")).assertExists()
    }

    @Test
    fun `a missed sentence is told the word was missed, not that it is not correct`() {
        val language: MutableState<CopyLanguage> = mutableStateOf(spanishScaffold)
        draw(mutableStateOf(missedSentence), language)

        shows("No tenías la palabra.")
        shows("La correcta: home")
        shows("Esta palabra volverá en unos minutos.")
        composeRule.onNode(hasText("No es correcto.", substring = true)).assertDoesNotExist()

        composeRule.runOnIdle { language.value = noScaffold }

        shows("You didn't have the word.")
        shows("The right answer: home")
        shows("This word will come back in a few minutes.")
        composeRule.onNode(hasText("That is not correct.", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `announces once that the word was missed`() {
        draw(missedSentence)

        val announcesTheMiss: SemanticsMatcher = hasText("No tenías la palabra.") and
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        composeRule.onAllNodes(announcesTheMiss).assertCountEquals(1)
    }

    @Test
    fun `draws the typed sentence and its verdict once it is the same`() {
        draw(
            recallingSentence(
                stage = ReviewUiState.SentenceStage.Writing,
                typed = "When do you go home?",
                step = ReviewUiState.ReviewStep.Correct(retainedLesson = null),
            ),
        )

        shows("Correcto.")
        composeRule.onNode(hasText("Volver a leer la frase")).assertDoesNotExist()
        composeRule.onNode(wayOn("Siguiente")).assertExists()
    }

    @Test
    fun `draws each sentence refusal with its retry`() {
        val lines: Map<ReviewRefusal, String> = mapOf(
            ReviewRefusal.SentenceAwaitingGrade to
                "Ya escribiste esta frase. Vuelve al repaso para decir si tenías la palabra.",
            ReviewRefusal.NoSentenceToGrade to
                "En esta tarjeta no hay ninguna frase que comparar. Vuelve al repaso para verla de nuevo.",
            ReviewRefusal.FrameNotShown to
                "Esta frase aún no se podía comparar. Vuelve al repaso para verla de nuevo.",
        )
        val shown: MutableState<ReviewUiState> = mutableStateOf(recallingSentence(stage = comparedStage))
        draw(shown)

        lines.forEach { (refusal: ReviewRefusal, line: String) ->
            composeRule.runOnIdle {
                shown.value =
                    recallingSentence(stage = comparedStage, step = ReviewUiState.ReviewStep.Refused(refusal))
            }
            shows(line)
            tap("Volver a intentarlo")
        }
        assertEquals(List(lines.size) { ReviewIntent.RetryTapped }, intents)
    }

    private fun shows(text: String) {
        composeRule.onNode(hasText(text, substring = true)).performScrollTo().assertIsDisplayed()
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun spansOf(sentence: String): List<AnnotatedString.Range<SpanStyle>> {
        val holdsSentence = SemanticsMatcher("holds exactly $sentence") { node ->
            node.config.getOrElseNullable(SemanticsProperties.Text) { null }
                ?.any { text: AnnotatedString -> text.text == sentence } == true
        }
        val sentenceNode: SemanticsNode =
            composeRule.onNode(holdsSentence, useUnmergedTree = true).fetchSemanticsNode()
        return sentenceNode.config[SemanticsProperties.Text].single().spanStyles
    }

    private fun marked(sentence: String, mark: TextDecoration): List<String> = spansOf(sentence)
        .filter { span -> span.item.textDecoration == mark }
        .map { span -> sentence.substring(span.start, span.end) }

    private fun draw(state: ReviewUiState): View = draw(mutableStateOf(state))

    private fun draw(
        shown: MutableState<ReviewUiState>,
        language: MutableState<CopyLanguage> = mutableStateOf(spanishScaffold),
    ): View {
        var hostView: View? = null
        composeRule.setContent {
            hostView = LocalView.current
            ProvideCopyLanguage(language = language.value) {
                MyGameTheme {
                    ReviewScreen(
                        state = shown.value,
                        onIntent = { intent: ReviewIntent -> intents += intent },
                        navigation = nowhere,
                    )
                }
            }
        }
        composeRule.waitForIdle()
        return requireNotNull(hostView)
    }
}
