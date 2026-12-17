package com.emm.mygame.feature.lessons.text

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.texts.OpenText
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
class LessonsTextVoiceScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonsTextIntent> = mutableListOf()

    private var open: OpenSentence? by mutableStateOf(null)

    @Test
    fun `each sentence of the text has its own Say it`() {
        show()

        assertEquals(courseText.sentences.size, sayLinks().fetchSemanticsNodes().size)
    }

    @Test
    fun `no voice control is drawn while no sentence is open`() {
        show()

        composeRule.onNodeWithText(RECORD).assertDoesNotExist()
    }

    @Test
    fun `tapping Say it names its sentence without the gloss beside its word`() {
        show()

        sayLinks()[0].performScrollTo().performClick()

        assertEquals(listOf(LessonsTextIntent.SayTapped(RIVER_SENTENCE)), intents)
    }

    @Test
    fun `only the open sentence's Say it is selected`() {
        open = openOn(HOUSE_SENTENCE)

        show()

        val selected: List<Boolean?> = sayLinks().fetchSemanticsNodes()
            .map { node: SemanticsNode -> node.config.getOrNull(SemanticsProperties.Selected) }
        assertEquals(listOf(false, true, false), selected)
    }

    @Test
    fun `one open sentence draws one set of controls`() {
        open = openOn(HOUSE_SENTENCE)

        show()

        assertEquals(1, composeRule.onAllNodesWithText(RECORD).fetchSemanticsNodes().size)
    }

    @Test
    fun `the controls of a sentence with a take ask for Listen, Record and Play yours`() {
        open = openOn(HOUSE_SENTENCE, hasTake = true)
        show()

        listOf(LISTEN, RECORD, PLAY_YOURS).forEach(::tap)

        assertEquals(
            listOf(LessonsTextIntent.ListenTapped, LessonsTextIntent.RecordTapped, LessonsTextIntent.PlayTakeTapped),
            intents,
        )
    }

    @Test
    fun `Stop ends the running take`() {
        open = openOn(HOUSE_SENTENCE, recorder = Recorder.Recording(left = 12.seconds))
        show()

        tap(STOP)

        assertEquals(listOf(LessonsTextIntent.StopTapped), intents)
    }

    @Test
    fun `a refused microphone draws its reason`() {
        open = openOn(HOUSE_SENTENCE, recorder = Recorder.Denied)

        show()

        composeRule.onNodeWithText(MICROPHONE_REFUSED).assertExists()
    }

    @Test
    fun `a refused microphone links to the phone's settings`() {
        open = openOn(HOUSE_SENTENCE, recorder = Recorder.Denied)
        show()

        tap(OPEN_SETTINGS)

        assertEquals(listOf(LessonsTextIntent.RecordSettingsTapped), intents)
    }

    @Test
    @Config(qualifiers = "es-w320dp-h480dp")
    fun `a sentence opened under the one that closed is brought into view`() {
        open = openOn(numberedSentence(0), hasTake = true)
        show(longText)
        sayLinks()[longText.sentences.lastIndex].performScrollTo()
        composeRule.onNodeWithText(numberedSentence(1)).performScrollTo()

        open = openOn(numberedSentence(1), hasTake = true)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(numberedSentence(1)).assertIsDisplayed()
    }

    private val longText: OpenText = courseText.copy(
        sentences = List(LONG_TEXT_SENTENCES) { index: Int -> listOf(FrameSpan(numberedSentence(index), null)) },
    )

    private fun numberedSentence(index: Int): String = "Sentence $index is here."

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

    private fun show(text: OpenText = courseText) {
        composeRule.setContent {
            MyGameTheme {
                LessonsTextScreen(
                    state = LessonsTextUiState.Reading(text, tapped = null, open = open),
                    onIntent = { intent: LessonsTextIntent -> intents += intent },
                    onLessonsOpen = {},
                )
            }
        }
    }

    private companion object {
        const val LONG_TEXT_SENTENCES: Int = 10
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
