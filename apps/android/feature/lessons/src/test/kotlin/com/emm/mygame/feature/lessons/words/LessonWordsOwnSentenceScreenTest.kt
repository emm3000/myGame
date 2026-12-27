package com.emm.mygame.feature.lessons.words

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.input.ImeAction
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val FIELD: String = "Tu frase con esta palabra"

private const val NOTICE: String = "Un modelo revisa tu frase y puede equivocarse. Tu frase va a Groq, " +
    "una empresa de Estados Unidos, y Groq no la guarda. No escribas nada privado."

private const val HOME_SENTENCE: String = "I go home after work."

@RunWith(RobolectricTestRunner::class)
class LessonWordsOwnSentenceScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private val reading: LessonWordsUiState.OutLoud = LessonWordsUiState.OutLoud(
        words = listOf(homeWord, waterWord),
        index = 0,
        isSaid = true,
        isQuiet = false,
        shownSupport = null,
        voice = quietVoice,
        ownSentence = null,
        offersOwnSentence = true,
    )

    private val eveningOpening: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 18, 30))

    private val hourOneOpening: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 1, 5))

    private val hourTwoOpening: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 2, 5))

    private val pastMidnight: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 0, 30))

    private val lateNight: Instant = localInstantOf(LocalDateTime.of(2026, 12, 8, 22, 0))

    private fun draw(sentence: OwnSentence) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = reading.copy(ownSentence = sentence),
                    visit = firstStudy,
                    onIntent = { intent: LessonWordsIntent -> intents += intent },
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
    }

    private fun answered(result: SentenceFeedbackResult, at: Instant = eveningOpening): OwnSentence =
        OwnSentence(HOME_SENTENCE, OwnSentence.Check.Answered(result, answeredAt = at))

    private val politeLine: SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun assertDrawn(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `an empty field is drawn under the notice`() {
        draw(OwnSentence.empty)

        composeRule.onNodeWithContentDescription(FIELD).performScrollTo().assertTextEquals("")
        val notice: SemanticsNode = composeRule.onNodeWithText(NOTICE).fetchSemanticsNode()
        val noticeBottom: Float = notice.positionInRoot.y + notice.size.height
        val fieldTop: Float = composeRule.onNodeWithContentDescription(FIELD).fetchSemanticsNode().positionInRoot.y
        assertTrue("the notice ends at $noticeBottom px, the field starts at $fieldTop px", noticeBottom <= fieldTop)
    }

    @Test
    fun `typing in the field writes the sentence`() {
        draw(OwnSentence.empty)

        composeRule.onNodeWithContentDescription(FIELD).performScrollTo().performTextInput(HOME_SENTENCE)

        assertEquals(listOf(LessonWordsIntent.OwnSentenceChanged(HOME_SENTENCE)), intents)
    }

    @Test
    fun `the field offers the keyboard a new line and no key that sends`() {
        draw(OwnSentence(HOME_SENTENCE, OwnSentence.Check.Unasked))

        composeRule.onNodeWithContentDescription(FIELD)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ImeAction, ImeAction.Default))
    }

    @Test
    fun `tapping Check asks to check the sentence`() {
        draw(OwnSentence(HOME_SENTENCE, OwnSentence.Check.Unasked))

        composeRule.onNodeWithText("Revisar mi frase").performScrollTo().performClick()

        assertEquals(listOf(LessonWordsIntent.CheckSentenceTapped), intents)
    }

    @Test
    fun `tapping Check closes the keyboard over the answer`() {
        draw(OwnSentence(HOME_SENTENCE, OwnSentence.Check.Unasked))
        composeRule.onNodeWithContentDescription(FIELD).performScrollTo().performClick()

        composeRule.onNodeWithText("Revisar mi frase").performScrollTo().performClick()

        composeRule.onNodeWithContentDescription(FIELD).assertIsNotFocused()
    }

    @Test
    fun `a check out draws its control busy`() {
        draw(OwnSentence(HOME_SENTENCE, OwnSentence.Check.Sending))

        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Revisando…"))
            .assertIsNotEnabled()
    }

    @Test
    fun `a natural answer draws its fixed copy`() {
        draw(answered(SentenceFeedbackResult.Natural))

        assertDrawn("Alguien que habla inglés con fluidez lo diría tal como lo escribiste.")
    }

    @Test
    fun `a corrected answer draws its kind alone`() {
        draw(answered(SentenceFeedbackResult.Corrected))

        composeRule.onNode(politeLine and hasText("Alguien que habla inglés", substring = true))
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals(
                "Alguien que habla inglés con fluidez no lo diría así. " +
                    "Cambia algo en tu frase y vuelve a revisarla.",
            )
    }

    @Test
    fun `a corrected answer keeps the sentence in the field`() {
        draw(answered(SentenceFeedbackResult.Corrected))

        composeRule.onNodeWithContentDescription(FIELD).performScrollTo().assertTextEquals(HOME_SENTENCE)
    }

    @Test
    fun `an unclear answer draws its fixed copy`() {
        draw(answered(SentenceFeedbackResult.Unclear))

        assertDrawn("La revisión no pudo entender qué significa tu frase. Prueba escribirla de otra forma.")
    }

    @Test
    fun `an unavailable check draws that the sentence was not checked`() {
        draw(answered(SentenceFeedbackResult.Unavailable))

        assertDrawn("La revisión no está disponible ahora. Tu frase no se revisó. Inténtalo más tarde.")
    }

    @Test
    fun `an unavailable check keeps the sentence in the field`() {
        draw(answered(SentenceFeedbackResult.Unavailable))

        composeRule.onNodeWithContentDescription(FIELD).performScrollTo().assertTextEquals(HOME_SENTENCE)
    }

    @Test
    fun `a spent budget draws the hour the next check opens today`() {
        val afternoon: Instant = localInstantOf(LocalDateTime.of(2026, 12, 9, 14, 0))

        draw(answered(SentenceFeedbackResult.BudgetSpent(eveningOpening), at = afternoon))

        assertDrawn("Las revisiones de frases de hoy se agotaron. La próxima estará disponible a las 18:30.")
    }

    @Test
    fun `a spent budget draws tomorrow when the next check opens after midnight`() {
        draw(answered(SentenceFeedbackResult.BudgetSpent(eveningOpening), at = lateNight))

        assertDrawn("Las revisiones de frases de hoy se agotaron. La próxima estará disponible mañana a las 18:30.")
    }

    @Test
    fun `a spent budget says a la before an opening the clock shows at hour 1 today`() {
        draw(answered(SentenceFeedbackResult.BudgetSpent(hourOneOpening), at = pastMidnight))

        assertDrawn("Las revisiones de frases de hoy se agotaron. La próxima estará disponible a la 01:05.")
    }

    @Test
    fun `a spent budget says a las before an opening the clock shows at hour 2 today`() {
        draw(answered(SentenceFeedbackResult.BudgetSpent(hourTwoOpening), at = pastMidnight))

        assertDrawn("Las revisiones de frases de hoy se agotaron. La próxima estará disponible a las 02:05.")
    }

    @Test
    fun `a spent budget says a la before an opening the clock shows at hour 1 tomorrow`() {
        draw(answered(SentenceFeedbackResult.BudgetSpent(hourOneOpening), at = lateNight))

        assertDrawn("Las revisiones de frases de hoy se agotaron. La próxima estará disponible mañana a la 01:05.")
    }

    @Test
    fun `a spent budget says a las before an opening the clock shows at hour 2 tomorrow`() {
        draw(answered(SentenceFeedbackResult.BudgetSpent(hourTwoOpening), at = lateNight))

        assertDrawn("Las revisiones de frases de hoy se agotaron. La próxima estará disponible mañana a las 02:05.")
    }

    @Test
    fun `a spent budget keeps the sentence in the field`() {
        draw(answered(SentenceFeedbackResult.BudgetSpent(eveningOpening)))

        composeRule.onNodeWithContentDescription(FIELD).performScrollTo().assertTextEquals(HOME_SENTENCE)
    }

    @Test
    fun `a refused sentence draws the refusal of its fault`() {
        draw(answered(SentenceFeedbackResult.Refused(OwnSentenceFault.TooLong)))

        assertDrawn("Escribe 200 caracteres o menos.")
    }
}

private fun localInstantOf(local: LocalDateTime): Instant =
    Instant.fromEpochMilliseconds(local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
