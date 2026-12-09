package com.emm.mygame.feature.school.words

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.RECORDING_CIRCLE
import com.emm.mygame.core.designsystem.control.RECORDING_TIME_LEFT
import com.emm.mygame.core.designsystem.control.RECORDING_TIME_LEFT_TEXT
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.LessonName
import com.emm.mygame.core.ui.voice.VoiceControlsState
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonWordsRecordScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private val ready: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        name = LessonName.Shelved(number = 1),
        theme = "A day in town",
        words = listOf(homeWord, waterWord),
        index = 0,
        remaining = null,
        wayOn = LessonWordsUiState.WayOn.Reviews,
        shownSupport = null,
        voice = quietVoice,
        isNextStepThisLesson = false,
        nextStep = studyLessonTwo,
    )

    private fun draw(recorder: VoiceControlsState.Recorder, hasTake: Boolean = false) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = ready.copy(voice = quietVoice.copy(recorder = recorder, hasTake = hasTake)),
                    onIntent = { intent: LessonWordsIntent -> intents += intent },
                    onWayOn = {},
                    onDone = {},
                )
            }
        }
    }

    private fun tap(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().performClick()
    }

    @Test
    fun `tapping Record asks to record the frame`() {
        draw(VoiceControlsState.Recorder.Ready)

        tap("Grabar")

        assertEquals(listOf(LessonWordsIntent.RecordTapped), intents)
    }

    @Test
    fun `tapping Stop while recording ends the take`() {
        draw(VoiceControlsState.Recorder.Recording(left = 12.seconds))

        tap("Detener")

        assertEquals(listOf(LessonWordsIntent.StopTapped), intents)
    }

    @Test
    fun `a running take draws its time left`() {
        draw(VoiceControlsState.Recorder.Recording(left = 9.seconds))

        composeRule
            .onNodeWithTag(RECORDING_TIME_LEFT, useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(RECORDING_TIME_LEFT_TEXT, "0:09"))
    }

    @Test
    fun `a running take draws its recording mark`() {
        draw(VoiceControlsState.Recorder.Recording(left = 9.seconds))

        composeRule.onNodeWithTag(RECORDING_CIRCLE, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `tapping Play yours with a take held plays it`() {
        draw(VoiceControlsState.Recorder.Ready, hasTake = true)

        tap("Escuchar la tuya")

        assertEquals(listOf(LessonWordsIntent.PlayTakeTapped), intents)
    }

    @Test
    fun `draws Play yours only once a take is held`() {
        draw(VoiceControlsState.Recorder.Ready)

        composeRule.onNodeWithText("Escuchar la tuya").assertDoesNotExist()
    }

    @Test
    fun `tapping Play yours while the next take records asks to play`() {
        draw(VoiceControlsState.Recorder.Recording(left = 12.seconds), hasTake = true)

        tap("Escuchar la tuya")

        assertEquals(listOf(LessonWordsIntent.PlayTakeTapped), intents)
    }

    @Test
    fun `draws no Play yours while a first take records`() {
        draw(VoiceControlsState.Recorder.Recording(left = 12.seconds))

        composeRule.onNodeWithText("Escuchar la tuya").assertDoesNotExist()
    }

    @Test
    fun `keeps Play yours beside a refused microphone`() {
        draw(VoiceControlsState.Recorder.Denied, hasTake = true)

        composeRule.onNodeWithText("Escuchar la tuya").assertExists()
    }

    @Test
    fun `draws why Record is blocked when the microphone was refused`() {
        draw(VoiceControlsState.Recorder.Denied)

        composeRule
            .onNodeWithText("Para grabar hace falta el micrófono. Permítelo en los ajustes de tu teléfono.")
            .assertExists()
    }

    @Test
    fun `tapping the settings button of a refused microphone opens the phone's settings`() {
        draw(VoiceControlsState.Recorder.Denied)

        tap("Abrir los ajustes")

        assertEquals(listOf(LessonWordsIntent.RecordSettingsTapped), intents)
    }

    @Test
    fun `a refused microphone draws no settings button while Record is ready`() {
        draw(VoiceControlsState.Recorder.Ready)

        composeRule.onNodeWithText("Abrir los ajustes").assertDoesNotExist()
    }
}
