package com.emm.mygame.feature.today

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.voice.OpenSentence
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class TodaySentenceVoiceScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<TodayIntent> = mutableListOf()

    private var open: OpenSentence? by mutableStateOf(null)

    @Test
    fun `each sentence has its own Say it`() {
        show(RIVER, HOME)

        assertEquals(2, sayLinks().fetchSemanticsNodes().size)
    }

    @Test
    fun `tapping Say it names its sentence`() {
        show(RIVER, HOME)

        sayLinks()[1].performScrollTo().performClick()

        assertEquals(listOf(TodayIntent.SayTapped(HOME)), intents)
    }

    @Test
    fun `Say it is at least 48 dp high`() {
        show(RIVER)

        sayLinks()[0].assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `only the open sentence's Say it is selected`() {
        open = openOn(HOME)

        show(RIVER, HOME)

        val selected: List<Boolean?> = sayLinks().fetchSemanticsNodes()
            .map { node: SemanticsNode -> node.config.getOrNull(SemanticsProperties.Selected) }
        assertEquals(listOf(false, true), selected)
    }

    @Test
    fun `no voice control is drawn while no sentence is open`() {
        show(RIVER, HOME)

        composeRule.onNodeWithText(RECORD).assertDoesNotExist()
    }

    @Test
    fun `one open sentence draws one set of controls`() {
        open = openOn(HOME)

        show(RIVER, HOME)

        assertEquals(1, composeRule.onAllNodesWithText(RECORD).fetchSemanticsNodes().size)
    }

    @Test
    fun `the controls of a sentence with a take ask for Listen, Record and Play yours`() {
        open = openOn(RIVER, hasTake = true)
        show(RIVER)

        listOf(LISTEN, RECORD, PLAY_YOURS).forEach(::tap)

        assertEquals(
            listOf(TodayIntent.ListenTapped, TodayIntent.RecordTapped, TodayIntent.PlayTakeTapped),
            intents,
        )
    }

    @Test
    fun `Stop ends the running take`() {
        open = openOn(RIVER, recorder = Recorder.Recording(left = 12.seconds))
        show(RIVER)

        tap(STOP)

        assertEquals(listOf(TodayIntent.StopTapped), intents)
    }

    @Test
    fun `Play yours stays tappable while the next take records`() {
        open = openOn(RIVER, recorder = Recorder.Recording(left = 12.seconds), hasTake = true)
        show(RIVER)

        tap(PLAY_YOURS)

        assertEquals(listOf(TodayIntent.PlayTakeTapped), intents)
    }

    @Test
    fun `a refused microphone draws its reason`() {
        open = openOn(RIVER, recorder = Recorder.Denied)

        show(RIVER)

        composeRule.onNodeWithText(MICROPHONE_REFUSED).assertExists()
    }

    @Test
    fun `a refused microphone links to the phone's settings`() {
        open = openOn(RIVER, recorder = Recorder.Denied)
        show(RIVER)

        tap(OPEN_SETTINGS)

        assertEquals(listOf(TodayIntent.RecordSettingsTapped), intents)
    }

    @Test
    @Config(qualifiers = "es-w320dp-h480dp")
    fun `a sentence opened under the one that closed is brought into view`() {
        open = openOn(RIVER, hasTake = true)
        show(RIVER, HOME, *List(SENTENCES_BELOW) { index: Int -> "Sentence $index is here." }.toTypedArray())
        sayLinks()[SENTENCES_BELOW].performScrollTo()
        composeRule.onNodeWithText(HOME).performScrollTo()

        open = openOn(HOME, hasTake = true)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(HOME).assertIsDisplayed()
    }

    private fun sayLinks(): SemanticsNodeInteractionCollection = composeRule.onAllNodesWithText(SAY_IT)

    private fun tap(label: String) {
        composeRule.onNodeWithText(label).performScrollTo().performClick()
    }

    private fun openOn(
        sentence: String,
        recorder: Recorder = Recorder.Ready,
        hasTake: Boolean = false,
    ): OpenSentence = OpenSentence(
        text = sentence,
        voice = VoiceControlsState(canListen = true, recorder = recorder, hasTake = hasTake, sounding = null),
    )

    private fun show(vararg sentences: String) {
        composeRule.setContent {
            MyGameTheme {
                TodayScreen(
                    state = contentOf(sentences.toList()),
                    onIntent = { intent: TodayIntent -> intents += intent },
                    navigation = TodayNavigation(
                        onLessonOpen = {},
                        onReviewsOpen = {},
                        onHoldoutCheckOpen = { _, _ -> },
                        onMapOpen = {},
                        onNewsOpen = {},
                        onTextOpen = {},
                        onNoTown = {},
                        onRecordSettingsOpen = {},
                    ),
                )
            }
        }
    }

    private fun contentOf(sentences: List<String>): TodayUiState.Content = TodayUiState.Content(
        eyebrow = TodayUiState.Eyebrow.WhatIsNext,
        first = TodayUiState.FirstCard.CaughtUp(TodayUiState.CaughtUpLine.NoReviewsDue, nextReview = null),
        gained = emptyList(),
        whatHappened = null,
        lesson = null,
        work = null,
        job = null,
        canDo = emptyList(),
        locked = emptyList(),
        start = TodayUiState.LessonStart.Idle,
        build = StartStatus.Idle,
        keepGoing = TodayUiState.KeepGoing.Frames(
            sentences = sentences.map { sentence: String -> listOf(FrameSpan(text = sentence, support = null)) },
            readWordSpans = emptySet(),
            tapped = null,
            open = open,
        ),
    )

    private companion object {
        const val RIVER: String = "I live by the river."
        const val HOME: String = "This is my home."
        const val SENTENCES_BELOW: Int = 8
        const val SAY_IT: String = "Dilo"
        const val LISTEN: String = "Escuchar"
        const val RECORD: String = "Grabar"
        const val STOP: String = "Detener"
        const val PLAY_YOURS: String = "Escuchar la tuya"
        const val OPEN_SETTINGS: String = "Abrir los ajustes"
        const val MICROPHONE_REFUSED: String =
            "Para grabar hace falta el micrófono. Permítelo en los ajustes de tu teléfono."
    }
}
