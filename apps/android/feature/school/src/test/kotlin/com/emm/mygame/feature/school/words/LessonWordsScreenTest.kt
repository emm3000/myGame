package com.emm.mygame.feature.school.words

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.frame.BLOCK_HUE
import com.emm.mygame.core.designsystem.frame.FRAME_STYLE
import com.emm.mygame.core.designsystem.frame.MyGameBlockHue
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.LessonName
import com.emm.mygame.core.uitesting.outlinedDoorOf
import com.emm.mygame.core.uitesting.textStyleOf
import com.emm.mygame.feature.school.secondLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.minutes

@RunWith(RobolectricTestRunner::class)
class LessonWordsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private val wayOns: MutableList<LessonWordsUiState.WayOn> = mutableListOf()

    private var doneCount: Int = 0

    private val finishedFirstWord: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        name = LessonName.Shelved(number = 1),
        theme = "A day in town",
        words = listOf(homeWord, waterWord),
        index = 0,
        remaining = null,
        wayOn = LessonWordsUiState.WayOn.Reviews,
        shownSupport = null,
        canListen = true,
        recorder = LessonWordsUiState.Recorder.Ready,
        hasTake = false,
        sounding = null,
        isNextStepThisLesson = false,
        nextStep = studyLessonTwo,
    )

    private val finishedLastWord: LessonWordsUiState.Reading = finishedFirstWord.copy(index = 1)

    private val runningFirstWord: LessonWordsUiState.Reading =
        finishedFirstWord.copy(remaining = 3.minutes, wayOn = null)

    private val runningLastWord: LessonWordsUiState.Reading = runningFirstWord.copy(index = 1)

    private val waitingLastWord: LessonWordsUiState.Reading = runningLastWord.copy(isNextStepThisLesson = true)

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
    @Config(qualifiers = "+w411dp-h891dp")
    fun `draws the lesson's time left in the body while it waits for the lesson's end`() {
        draw(waitingLastWord)

        composeRule.onNode(hasText("3\u00A0min") and hasAnyAncestor(hasScrollAction())).assertExists()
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

        val pills: List<Int> = listOf(finishedFirstWord, finishedLastWord, runningFirstWord, runningLastWord)
            .map { shown: LessonWordsUiState ->
                state.value = shown
                composeRule.waitForIdle()
                inkPills().fetchSemanticsNodes().size
            }

        assertEquals(listOf(1, 1, 1, 1), pills)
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
    fun `offers no way on while the lesson runs`() {
        draw(runningFirstWord)

        composeRule.onAllNodesWithText("Empezar los repasos").assertCountEquals(0)
    }

    @Test
    fun `shows the time left while the lesson runs`() {
        draw(runningFirstWord)

        composeRule.onNodeWithText("3\u00A0min").assertExists()
    }

    @Test
    fun `sets the slot's title beside the working dots in caption on the muted ink`() {
        var muted: Color = Color.Unspecified
        composeRule.setContent {
            MyGameTheme {
                muted = MyGameTheme.colors.inkMuted
                LessonWordsScreen(state = runningFirstWord, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }

        val title: TextStyle = textStyleOf(composeRule, "En estudio")
        assertEquals(15.sp, title.fontSize)
        assertEquals(FontWeight.Normal, title.fontWeight)
        assertEquals(muted, title.color)
    }

    @Test
    fun `asks for the next word from the way on while the lesson runs`() {
        draw(runningFirstWord)

        wayOn("Siguiente palabra").performScrollTo().performClick()

        assertEquals(listOf<LessonWordsIntent>(LessonWordsIntent.NextWordTapped), intents)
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
    fun `says the reviews follow on the last word of a running lesson`() {
        draw(runningLastWord)

        composeRule.onNodeWithText("Cuando termine la lección, empiezan los repasos.").assertExists()
    }

    @Test
    fun `returns to the opener from the way on of a running lesson's last word while the step is elsewhere`() {
        draw(runningLastWord)

        wayOn("Continuar").performScrollTo().performClick()

        assertEquals(1, doneCount)
    }

    @Test
    @Config(qualifiers = "+w411dp-h891dp")
    fun `returns to the opener from one enabled Continue on the last word of the town's next lesson while it runs`() {
        draw(waitingLastWord)

        wayOn("Continuar").performScrollTo().assertIsEnabled().performClick()

        composeRule.onNodeWithText("Empezar los repasos").assertDoesNotExist()
        composeRule.onNodeWithText("Tu siguiente paso", ignoreCase = true).assertDoesNotExist()
        assertEquals(emptyList<LessonWordsUiState.WayOn>(), wayOns)
        assertEquals(1, doneCount)
    }

    @Test
    fun `says the reviews follow in muted plain text on the last word of the town's next lesson while it runs`() {
        var muted: Color = Color.Unspecified
        composeRule.setContent {
            MyGameTheme {
                muted = MyGameTheme.colors.inkMuted
                LessonWordsScreen(state = waitingLastWord, onIntent = {}, onWayOn = {}, onDone = {})
            }
        }

        val then: SemanticsMatcher = hasText("Cuando termine la lección, empiezan los repasos.") and
            hasTestTag(INK_PILL).not()
        assertEquals(muted, textStyleOf(composeRule, then).color)
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `draws the time left and the position once at font scale 2 on a 360 by 640 window`() {
        draw(waitingLastWord)

        composeRule.onAllNodes(hasText("3\u00A0min")).assertCountEquals(1)
        composeRule.onAllNodes(hasText("2 de 2", substring = true)).assertCountEquals(1)
    }

    @Test
    fun `returns to the opener from the way on when nothing can be read`() {
        draw(LessonWordsUiState.NothingToRead(studyLessonTwo))

        wayOn("Continuar").performScrollTo().performClick()

        assertEquals(1, doneCount)
    }

    @Test
    fun `says so when nothing can be read`() {
        draw(LessonWordsUiState.NothingToRead(studyLessonTwo))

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

    private fun inkPills(): SemanticsNodeInteractionCollection = composeRule.onAllNodesWithTag(INK_PILL)

    private fun headingFontSize(): TextUnit =
        composeRule.onNode(hasText("home hogar") and SemanticsMatcher.keyIsDefined(FRAME_STYLE))
            .fetchSemanticsNode().config[FRAME_STYLE].fontSize

    private companion object {
        val halfWay: ProgressBarRangeInfo = ProgressBarRangeInfo(0.5f, 0f..1f)
    }
}
