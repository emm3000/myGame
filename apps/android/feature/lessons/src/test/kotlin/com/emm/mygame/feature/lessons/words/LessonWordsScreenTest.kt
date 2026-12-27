package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.frame.BLOCK_HUE
import com.emm.mygame.core.designsystem.frame.FRAME_STYLE
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence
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

    private var reviewsOpenCount: Int = 0

    private var closeCount: Int = 0

    private val finishedFirstWord: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        number = 1,
        theme = "A day at work",
        words = listOf(homeWord, waterWord),
        index = 0,
        outLoudWords = listOf(homeWord, waterWord),
        keptCount = 0,
        shownSupport = null,
        voice = quietVoice,
    )

    private val finishedLastWord: LessonWordsUiState.Reading = finishedFirstWord.copy(index = 1)

    private val firstSaid: LessonWordsUiState.OutLoud = finishedFirstWord.outLoud().copy(isSaid = true)

    private val lastSaid: LessonWordsUiState.OutLoud = firstSaid.copy(index = 1)

    private fun draw(state: LessonWordsUiState) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state,
                    visit = firstStudy,
                    onIntent = { intent: LessonWordsIntent -> intents += intent },
                    onReviewsOpen = { reviewsOpenCount += 1 },
                    onHomeOpen = {},
                    onClose = { closeCount += 1 },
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
    fun `moves the progress of the first part with the word`() {
        draw(finishedFirstWord)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, halfWay))
            .assertExists()
    }

    @Test
    fun `the bar tells a screen reader the first part is full at its last word`() {
        draw(finishedLastWord)

        composeRule
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, firstPartFull))
            .assertExists()
    }

    @Test
    fun `a word leaves no space over it for a count of kept words it does not draw`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord.copy(keptCount = 2))
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
        val contentTop: Float = topOf(hasText("2 más están cerca de su repaso"))

        state.value = finishedFirstWord
        composeRule.waitForIdle()

        assertEquals(contentTop, topOf(SemanticsMatcher.keyIsDefined(BLOCK_HUE)))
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
    fun `holds at most one ink pill on each screen of the first two parts`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }

        val firstToSay: LessonWordsUiState = finishedFirstWord.outLoud()
        val pills: List<Int> = listOf(finishedFirstWord, finishedLastWord, firstToSay, firstSaid, lastSaid)
            .map { shown: LessonWordsUiState ->
                state.value = shown
                composeRule.waitForIdle()
                inkPills().fetchSemanticsNodes().size
            }

        assertEquals(List(5) { 1 }, pills)
    }

    @Test
    fun `changes the hue with the next word`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
        composeRule.onNode(SemanticsMatcher.expectValue(BLOCK_HUE, MyGameBlockHue.Peach)).assertExists()

        state.value = finishedLastWord
        composeRule.waitForIdle()

        composeRule.onNode(SemanticsMatcher.expectValue(BLOCK_HUE, MyGameBlockHue.Mint)).assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h320dp")
    fun `the next word opens at the top`() {
        val state: MutableState<LessonWordsUiState> = mutableStateOf(finishedFirstWord)
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
        composeRule.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        assertTrue("the first word is scrolled", scrolled() > 0f)

        state.value = finishedLastWord

        composeRule.waitForIdle()
        assertEquals(0f, scrolled())
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `the next sentence opens at the top after an own sentence left in its field`() {
        val written: OwnSentence = OwnSentence("I go home after work.", OwnSentence.Check.Unasked)
        val state: MutableState<LessonWordsUiState> = mutableStateOf(firstSaid.copy(ownSentence = written))
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo().performClick()
        assertTrue("the sentence is scrolled", scrolled() > 0f)

        state.value = lastSaid

        composeRule.waitForIdle()
        assertEquals(0f, scrolled())
    }

    @Test
    @Config(qualifiers = "+w360dp-h480dp")
    fun `the scroll stays while the learner works on one word`() {
        val sentence: OwnSentence = OwnSentence("I go home after work.", OwnSentence.Check.Unasked)
        val answer: OwnSentence.Check = OwnSentence.Check.Answered(SentenceFeedbackResult.Natural, answeredAt)
        val recorded: VoiceControlsState = quietVoice.copy(hasTake = true)
        val state: MutableState<LessonWordsUiState> = mutableStateOf(firstSaid.copy(ownSentence = OwnSentence.empty))
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state.value,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo()
        val scrolledBefore: Float = scrolled()

        val scrolledAfter: List<Float> = listOf(
            firstSaid.copy(ownSentence = sentence),
            firstSaid.copy(ownSentence = sentence.copy(check = OwnSentence.Check.Sending)),
            firstSaid.copy(ownSentence = sentence.copy(check = answer)),
            firstSaid.copy(ownSentence = sentence, voice = recorded),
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
        val written: LessonWordsUiState = lastSaid.copy(ownSentence = OwnSentence.empty)
        val restoration: StateRestorationTester = StateRestorationTester(composeRule)
        restoration.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = written,
                    visit = firstStudy,
                    onIntent = {},
                    onReviewsOpen = {},
                    onHomeOpen = {},
                    onClose = {},
                )
            }
        }
        composeRule.onNode(hasSetTextAction()).performScrollTo()
        val scrolledBefore: Float = scrolled()

        restoration.emulateSavedInstanceStateRestore()

        assertTrue("the word is scrolled", scrolledBefore > 0f)
        assertEquals(scrolledBefore, scrolled())
    }

    @Test
    fun `asks for the next word, not the reviews, from the way on before the last word`() {
        draw(finishedFirstWord)

        wayOn("Siguiente palabra").performScrollTo().performClick()

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.NextWordTapped), intents)
        assertEquals(0, reviewsOpenCount)
    }

    @Test
    fun `opens the reviews from the way on of the last sentence`() {
        draw(lastSaid)

        wayOn("Empezar los repasos").performScrollTo().performClick()

        assertEquals(1, reviewsOpenCount)
    }

    @Test
    fun `returns to the opener from the way on when nothing can be read`() {
        draw(LessonWordsUiState.NothingToRead)

        wayOn("Continuar").performScrollTo().performClick()

        assertEquals(1, closeCount)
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

    private fun topOf(matcher: SemanticsMatcher): Float =
        composeRule.onNode(matcher).fetchSemanticsNode().positionInRoot.y

    private fun inkPills(): SemanticsNodeInteractionCollection = composeRule.onAllNodesWithTag(INK_PILL)

    private fun headingFontSize(): TextUnit =
        composeRule.onNode(hasText("home hogar") and SemanticsMatcher.keyIsDefined(FRAME_STYLE))
            .fetchSemanticsNode().config[FRAME_STYLE].fontSize

    private companion object {
        val answeredAt: Instant = Instant.parse("2026-11-05T10:00:00Z")
        val halfWay: ProgressBarRangeInfo = ProgressBarRangeInfo(0.5f / 3, 0f..1f)
        val firstPartFull: ProgressBarRangeInfo = ProgressBarRangeInfo(1f / 3, 0f..1f)
    }
}
