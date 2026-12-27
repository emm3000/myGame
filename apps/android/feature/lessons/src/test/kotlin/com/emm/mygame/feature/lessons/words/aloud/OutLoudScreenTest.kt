package com.emm.mygame.feature.lessons.words.aloud

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import com.emm.mygame.core.designsystem.frame.MARKED_WORD
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.feature.lessons.words.LessonWordsIntent
import com.emm.mygame.feature.lessons.words.LessonWordsScreen
import com.emm.mygame.feature.lessons.words.LessonWordsUiState
import com.emm.mygame.feature.lessons.words.aguaOnTap
import com.emm.mygame.feature.lessons.words.drinkWaterWord
import com.emm.mygame.feature.lessons.words.firstStudy
import com.emm.mygame.feature.lessons.words.homeWord
import com.emm.mygame.feature.lessons.words.plainSpanOf
import com.emm.mygame.feature.lessons.words.quietVoice
import com.emm.mygame.feature.lessons.words.waterDefinitionOnTap
import com.emm.mygame.feature.lessons.words.waterWord
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val SAY: String = "Di la frase entera"

private const val SHOW: String = "Ya la dije. Mostrarla"

@RunWith(RobolectricTestRunner::class)
class OutLoudScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private var closeCount: Int = 0

    private val hidden: LessonWordsUiState.OutLoud = LessonWordsUiState.OutLoud(
        words = listOf(homeWord, waterWord),
        index = 0,
        isSaid = false,
        isQuiet = false,
        shownSupport = null,
        voice = quietVoice,
        ownSentence = null,
        offersOwnSentence = true,
    )

    private val shown: LessonWordsUiState.OutLoud = hidden.copy(isSaid = true)

    private val quiet: LessonWordsUiState.OutLoud = hidden.copy(isQuiet = true)

    private val lookForwardTo: LearnerSnapshot.WordReading = LearnerSnapshot.WordReading(
        id = WordId("word-look-forward-to"),
        word = "look forward to",
        frame = listOf(
            plainSpanOf("I "),
            readSpanOf("look"),
            plainSpanOf(" "),
            readSpanOf("forward"),
            plainSpanOf(" "),
            readSpanOf("to"),
            plainSpanOf(" the weekend."),
        ),
        support = WordSupport(
            shown = WordSupport.Shown.Beside,
            text = "esperar con ganas",
            language = WordSupport.Language.Spanish,
        ),
    )

    private fun readSpanOf(text: String): KeepGoingSpan =
        KeepGoingSpan(span = FrameSpan(text = text, support = null), isReadWord = true)

    private fun draw(state: LessonWordsUiState) {
        draw(state = mutableStateOf(state), onSaid = {})
    }

    private fun draw(state: MutableState<LessonWordsUiState>, onSaid: () -> Unit) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = { intent: LessonWordsIntent ->
                        intents += intent
                        if (intent == LessonWordsIntent.SaidTapped) onSaid()
                    },
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = { closeCount += 1 },
                )
            }
        }
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun drawnCount(text: String): Int = composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().size

    private fun localeOf(meaning: String): LocaleList? {
        val drawn: AnnotatedString = composeRule.onNodeWithText(meaning, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .single()
        return drawn.spanStyles.singleOrNull()?.item?.localeList
    }

    @Test
    fun `the sentence lacks its word until the learner says it was said`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(hidden)
        draw(state) { state.value = shown }
        val gappedBefore: Int = drawnCount("This is my ____.")
        val wholeBefore: Int = drawnCount("This is my home.")

        tap(SHOW)

        assertEquals(
            listOf(1, 0, 0, 1),
            listOf(gappedBefore, wholeBefore, drawnCount("This is my ____."), drawnCount("This is my home.")),
        )
    }

    @Test
    fun `only the first sentence of a lesson asks to say it whole`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(hidden)
        draw(state, onSaid = {})
        val asksAtTheFirst: Int = drawnCount(SAY)

        state.value = hidden.copy(index = 1)
        composeRule.waitForIdle()

        assertEquals(listOf(1, 0), listOf(asksAtTheFirst, drawnCount(SAY)))
    }

    @Test
    fun `no sentence asks to be said again after the voice`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(hidden)
        draw(state, onSaid = {})

        val asks: List<Int> = listOf(hidden, shown, quiet, shown.copy(index = 1)).map { next: LessonWordsUiState ->
            state.value = next
            composeRule.waitForIdle()
            drawnCount("Escucha y repítela")
        }

        assertEquals(listOf(0, 0, 0, 0), asks)
    }

    @Test
    fun `the meaning stands under the sentence shown, with I can't talk now on and off`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(shown)
        draw(state, onSaid = {})
        val meaningsOff: Int = drawnCount("hogar")

        state.value = quiet
        composeRule.waitForIdle()

        assertEquals(listOf(1, 1), listOf(meaningsOff, drawnCount("hogar")))
    }

    @Test
    fun `a unit leaves one gap for each of its words`() {
        draw(hidden.copy(words = listOf(lookForwardTo)))

        assertEquals(1, drawnCount("I ____ ____ ____ the weekend."))
    }

    @Test
    fun `the sentence to say is drawn under the word's meaning`() {
        draw(hidden)

        composeRule.onNodeWithText("hogar").assertExists()
    }

    @Test
    fun `the sentence to say draws a meaning that waits for a tap in the words`() {
        draw(hidden.copy(words = listOf(drinkWaterWord(aguaOnTap))))

        composeRule.onNodeWithText("agua").assertExists()
    }

    @Test
    fun `the meaning over the sentence to say is read in its own language`() {
        draw(hidden.copy(words = listOf(drinkWaterWord(waterDefinitionOnTap))))

        assertEquals(LocaleList("en"), localeOf("clear liquid that people drink"))
    }

    @Test
    fun `the meaning under the sentence shown is read in its own language`() {
        draw(shown.copy(words = listOf(drinkWaterWord(waterDefinitionOnTap))))

        assertEquals(LocaleList("en"), localeOf("clear liquid that people drink"))
    }

    @Test
    fun `the sentence shown marks its own word`() {
        draw(shown)

        composeRule
            .onNode(SemanticsMatcher.expectValue(MARKED_WORD, "home"), useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun `a sentence still to say offers no voice`() {
        draw(hidden)

        assertEquals(listOf(0, 0), listOf(drawnCount("Escuchar"), drawnCount("Grabar")))
    }

    @Test
    fun `the sentence shown offers Listen and Record`() {
        draw(shown)

        assertEquals(listOf(1, 1), listOf(drawnCount("Escuchar"), drawnCount("Grabar")))
    }

    @Test
    fun `with I can't talk now on the sentence offers Listen and no Record`() {
        draw(quiet)

        assertEquals(listOf(1, 0), listOf(drawnCount("Escuchar"), drawnCount("Grabar")))
    }

    @Test
    fun `with I can't talk now on no line asks to say the sentence`() {
        draw(quiet)

        val asks: List<String> = listOf(SAY, SHOW)
        assertEquals(listOf(0, 0), asks.map(::drawnCount))
    }

    @Test
    fun `the switch asks to turn I can't talk now on`() {
        draw(hidden)

        composeRule.onNodeWithText("Ahora no puedo hablar").assertIsOff().performScrollTo().performClick()

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.QuietSwitched(isQuiet = true)), intents)
    }

    @Test
    fun `the own sentence waits behind its link`() {
        draw(shown)

        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
        tap("Escribe tu propia frase")

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.OwnSentenceOpened), intents)
    }

    @Test
    fun `an own sentence opened draws its field and no link`() {
        draw(shown.copy(ownSentence = OwnSentence.empty))

        composeRule.onNode(hasSetTextAction()).assertExists()
        assertEquals(0, drawnCount("Escribe tu propia frase"))
    }

    @Test
    fun `a sentence shown leads to the next one`() {
        draw(shown)

        tap("Siguiente palabra")

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.NextWordTapped), intents)
    }

    @Test
    fun `the bar fills the second part once a sentence is shown`() {
        draw(shown)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, secondPartHalfDone))
            .assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `the close button stays drawn while the sentence scrolls`() {
        draw(shown.copy(ownSentence = OwnSentence.empty))
        composeRule.onNodeWithText("Siguiente palabra").performScrollTo()

        composeRule.onNodeWithContentDescription("Cerrar").assertIsDisplayed().performClick()

        assertEquals(1, closeCount)
    }

    private companion object {
        val secondPartHalfDone: ProgressBarRangeInfo = ProgressBarRangeInfo(1.5f / 3, 0f..1f)
    }
}
