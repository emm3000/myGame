package com.emm.mygame.feature.school.words

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.LessonName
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
        canListen = true,
        recorder = LessonWordsUiState.Recorder.Ready,
        isNextStepThisLesson = false,
        nextStep = studyLessonTwo,
    )

    private fun draw(recorder: LessonWordsUiState.Recorder) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = ready.copy(recorder = recorder),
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
        draw(LessonWordsUiState.Recorder.Ready)

        tap("Grabar")

        assertEquals(listOf(LessonWordsIntent.RecordTapped), intents)
    }

    @Test
    fun `tapping Stop while recording ends the take`() {
        draw(LessonWordsUiState.Recorder.Recording)

        tap("Detener")

        assertEquals(listOf(LessonWordsIntent.StopTapped), intents)
    }

    @Test
    fun `tapping Play yours with a take held plays it`() {
        draw(LessonWordsUiState.Recorder.TakeHeld)

        tap("Escuchar la tuya")

        assertEquals(listOf(LessonWordsIntent.PlayTakeTapped), intents)
    }

    @Test
    fun `draws Play yours only once a take is held`() {
        draw(LessonWordsUiState.Recorder.Ready)

        composeRule.onNodeWithText("Escuchar la tuya").assertDoesNotExist()
    }

    @Test
    fun `draws why Record is blocked when the microphone was refused`() {
        draw(LessonWordsUiState.Recorder.Denied)

        composeRule
            .onNodeWithText("Para grabar hace falta el micrófono. Permítelo en los ajustes de tu teléfono.")
            .assertExists()
    }

    @Test
    fun `tapping the settings button of a refused microphone opens the phone's settings`() {
        draw(LessonWordsUiState.Recorder.Denied)

        tap("Abrir los ajustes")

        assertEquals(listOf(LessonWordsIntent.RecordSettingsTapped), intents)
    }

    @Test
    fun `a refused microphone draws no settings button while Record is ready`() {
        draw(LessonWordsUiState.Recorder.Ready)

        composeRule.onNodeWithText("Abrir los ajustes").assertDoesNotExist()
    }
}
