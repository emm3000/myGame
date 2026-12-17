package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.frame.BLOCK_HUE
import com.emm.mygame.core.designsystem.frame.FRAME_STYLE
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.core.uitesting.outlinedDoorOf
import com.emm.mygame.feature.lessons.secondLesson
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LessonWordsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private val wayOns: MutableList<LessonWordsUiState.WayOn> = mutableListOf()

    private var doneCount: Int = 0

    private val finishedFirstWord: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        number = 1,
        theme = "A day at work",
        words = listOf(homeWord, waterWord),
        index = 0,
        wayOn = LessonWordsUiState.WayOn.Reviews,
        shownSupport = null,
        voice = quietVoice,
    )

    private val finishedLastWord: LessonWordsUiState.Reading = finishedFirstWord.copy(index = 1)

    private fun draw(state: LessonWordsUiState) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state,
                    onIntent = { intent: LessonWordsIntent -> intents += intent },
                    onWayOn = { wayOn: LessonWordsUiState.WayOn -> wayOns += wayOn },
                    onDone = { doneCount += 1 },
                )
            }
        }
    }

    @Test
    fun `shows one word at a time with its gloss and frame`() {
        draw(finishedFirstWord)

        composeRule.onNodeWithText("home hogar").assertExists()
        composeRule.onNodeWithText("This is my home.").assertExists()
        composeRule.onNodeWithText("water").assertDoesNotExist()
    }

    @Test
    fun `sets the word at 44 sp on a phone`() {
        draw(finishedFirstWord)

        assertEquals(44.sp, headingFontSize())
    }

    @Test
    @Config(qualifiers = "+w900dp-h1200dp")
    fun `sets the word at 52 sp on a wide window`() {
        draw(finishedFirstWord)

        assertEquals(52.sp, headingFontSize())
    }

    @Test
    @Config(qualifiers = "+w411dp-h891dp")
    fun `draws the word's position in the body, right above its track`() {
        draw(finishedFirstWord.copy(words = listOf(homeWord, waterWord, farmWord), index = 1))

        val position: DpRect = composeRule
            .onNode(hasText("Palabra 2 de 3") and hasAnyAncestor(hasScrollAction()), useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val track: DpRect = composeRule
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .getUnclippedBoundsInRoot()
        assertTrue(position.bottom <= track.top)
        assertTrue(track.top - position.bottom <= MyGameSpacing.step2)
    }

    @Test
    fun `moves the progress line with the word`() {
        draw(finishedFirstWord)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, halfWay))
            .assertExists()
    }

    @Test
    fun `draws the place's silhouette where the word names one`() {
        draw(finishedFirstWord.copy(words = listOf(farmWord)))

        composeRule.onNodeWithTag(WORD_SILHOUETTE, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `draws no silhouette for a word that names no place`() {
        draw(finishedLastWord)

        composeRule.onNodeWithTag(WORD_SILHOUETTE, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `holds at most one ink pill on the words`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(state = state.value, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }

        val pills: List<Int> = listOf(finishedFirstWord, finishedLastWord)
            .map { shown: LessonWordsUiState ->
                state.value = shown
                composeRule.waitForIdle()
                inkPills().fetchSemanticsNodes().size
            }

        assertEquals(listOf(1, 1), pills)
    }

    @Test
    fun `changes the hue with the next word`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(state = state.value, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }
        composeRule.onNode(SemanticsMatcher.expectValue(BLOCK_HUE, MyGameBlockHue.Peach)).assertExists()

        state.value = finishedLastWord
        composeRule.waitForIdle()

        composeRule.onNode(SemanticsMatcher.expectValue(BLOCK_HUE, MyGameBlockHue.Mint)).assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `the next word opens at the top`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(state = state.value, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        composeRule.onNodeWithText("Lección 1").assertIsNotDisplayed()

        state.value = finishedLastWord

        composeRule.onNodeWithText("Lección 1").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `the next word opens at the top after a sentence left in its field`() {
        val written: OwnSentence = OwnSentence("I go home after work.", OwnSentence.Check.Unasked)
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord.copy(ownSentence = written))
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(state = state.value, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        composeRule.onNodeWithText("Lección 1").assertIsNotDisplayed()

        state.value = finishedLastWord

        composeRule.waitForIdle()
        assertEquals(0f, scrolled())
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `the scroll stays while the learner works on one word`() {
        val sentence: OwnSentence = OwnSentence("I go home after work.", OwnSentence.Check.Unasked)
        val answer: OwnSentence.Check = OwnSentence.Check.Answered(SentenceFeedbackResult.Natural, answeredAt)
        val recorded: VoiceControlsState = quietVoice.copy(hasTake = true)
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(state = state.value, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo()
        val scrolledBefore: Float = scrolled()

        val scrolledAfter: List<Float> = listOf(
            finishedFirstWord.copy(shownSupport = LessonWordsUiState.ShownSupport.Word),
            finishedFirstWord.copy(ownSentence = sentence.copy(check = OwnSentence.Check.Sending)),
            finishedFirstWord.copy(ownSentence = sentence.copy(check = answer)),
            finishedFirstWord.copy(voice = recorded),
        ).map { next: LessonWordsUiState ->
            state.value = next
            composeRule.waitForIdle()
            scrolled()
        }

        assertTrue("the word is scrolled", scrolledBefore > 0f)
        assertEquals(List(scrolledAfter.size) { scrolledBefore }, scrolledAfter)
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `the scroll stays when the screen is restored on the same word`() {
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        restoration.setContent {
            MyGameTheme {
                LessonWordsScreen(state = finishedLastWord, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo()
        val scrolledBefore: Float = scrolled()

        restoration.emulateSavedInstanceStateRestore()

        assertTrue("the word is scrolled", scrolledBefore > 0f)
        assertEquals(scrolledBefore, scrolled())
    }

    @Test
    fun `opens the reviews from the way on's outlined door before the last word`() {
        draw(finishedFirstWord)

        composeRule.onNode(outlinedDoorOf("Empezar los repasos"), useUnmergedTree = true)
            .performScrollTo()
            .performClick()

        assertEquals(listOf<LessonWordsUiState.WayOn>(LessonWordsUiState.WayOn.Reviews), wayOns)
    }

    @Test
    fun `opens the next lesson from the way on's outlined door before the last word`() {
        draw(finishedFirstWord.copy(wayOn = LessonWordsUiState.WayOn.Lesson(secondLesson)))

        composeRule.onNode(outlinedDoorOf("Siguiente lección"), useUnmergedTree = true).performScrollTo().performClick()

        assertEquals(listOf<LessonWordsUiState.WayOn>(LessonWordsUiState.WayOn.Lesson(secondLesson)), wayOns)
    }

    @Test
    fun `asks for the next word, not the reviews, from the way on before the last word`() {
        draw(finishedFirstWord)

        wayOn("Siguiente palabra").performScrollTo().performClick()

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.NextWordTapped), intents)
        assertEquals(emptyList<LessonWordsUiState.WayOn>(), wayOns)
    }

    @Test
    fun `opens the next lesson from the way on of a walk's last word`() {
        draw(finishedLastWord.copy(wayOn = LessonWordsUiState.WayOn.Lesson(secondLesson)))

        wayOn("Siguiente lección").performScrollTo().performClick()

        assertEquals(listOf<LessonWordsUiState.WayOn>(LessonWordsUiState.WayOn.Lesson(secondLesson)), wayOns)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `draws the position once at font scale 2 on a 360 by 640 window`() {
        draw(finishedLastWord)

        composeRule.onAllNodes(hasText("2 de 2", substring = true)).assertCountEquals(1)
    }

    @Test
    fun `opens the reviews from the way on of the last word`() {
        draw(finishedLastWord)

        wayOn("Empezar los repasos").performScrollTo().performClick()

        assertEquals(listOf<LessonWordsUiState.WayOn>(LessonWordsUiState.WayOn.Reviews), wayOns)
    }

    @Test
    fun `titles the reading with the lesson's number`() {
        draw(finishedFirstWord)

        composeRule.onNodeWithText("Lección 1").assertExists()
    }

    @Test
    fun `returns to the opener from the way on when nothing can be read`() {
        draw(LessonWordsUiState.NothingToRead)

        wayOn("Continuar").performScrollTo().performClick()

        assertEquals(1, doneCount)
    }

    @Test
    fun `says so when nothing can be read`() {
        draw(LessonWordsUiState.NothingToRead)

        composeRule.onNodeWithText("Ahora no hay palabras para leer.").assertExists()
    }

    @Test
    fun `retries a failed read from its banner`() {
        draw(LessonWordsUiState.Failed)

        composeRule.onNodeWithText("Volver a intentarlo").performClick()

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.RetryTapped), intents)
    }

    private val inScroll: SemanticsMatcher = hasAnyAncestor(hasScrollAction())

    private fun wayOn(label: String): SemanticsNodeInteraction = composeRule.onNode(
        hasTestTag(INK_PILL) and (hasContentDescription(label, substring = true) or hasText(label)) and inScroll,
    )

    private fun scrolled(): Float = composeRule.onNode(hasScrollAction())
        .fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    private fun inkPills(): SemanticsNodeInteractionCollection = composeRule.onAllNodesWithTag(INK_PILL)

    private fun headingFontSize(): TextUnit =
        composeRule.onNode(hasText("home hogar") and SemanticsMatcher.keyIsDefined(FRAME_STYLE))
            .fetchSemanticsNode().config[FRAME_STYLE].fontSize

    private companion object {
        val answeredAt: Instant = Instant.parse("2026-11-05T10:00:00Z")
        val halfWay: ProgressBarRangeInfo = ProgressBarRangeInfo(0.5f, 0f..1f)
    }
}
