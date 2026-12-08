package com.emm.mygame.feature.school.words

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.LessonName
import com.emm.mygame.core.ui.voice.VoiceControlsState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonWordsSoundingScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private val quiet: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
        name = LessonName.Shelved(number = 1),
        theme = "A day in town",
        words = listOf(homeWord, waterWord),
        index = 0,
        remaining = null,
        wayOn = LessonWordsUiState.WayOn.Reviews,
        shownSupport = null,
        voice = quietVoice.copy(hasTake = true),
        isNextStepThisLesson = false,
        nextStep = studyLessonTwo,
    )

    private fun draw(sounding: VoiceControlsState.Sounding?) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = quiet.copy(voice = quiet.voice.copy(sounding = sounding)),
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
    fun `Listen reads Stop while the voice sounds and Play yours keeps its label`() {
        draw(VoiceControlsState.Sounding.Voice)

        composeRule.onNodeWithText("Escuchar").assertDoesNotExist()
        composeRule.onNodeWithText("Escuchar la tuya").assertExists()
        tap("Detener")

        assertEquals(listOf(LessonWordsIntent.ListenTapped), intents)
    }

    @Test
    fun `Play yours reads Stop while the take sounds and Listen keeps its label`() {
        draw(VoiceControlsState.Sounding.Take)

        composeRule.onNodeWithText("Escuchar la tuya").assertDoesNotExist()
        composeRule.onNodeWithText("Escuchar").assertExists()
        tap("Detener")

        assertEquals(listOf(LessonWordsIntent.PlayTakeTapped), intents)
    }

    @Test
    fun `no button reads Stop while nothing sounds`() {
        draw(sounding = null)

        composeRule.onNodeWithText("Detener").assertDoesNotExist()
    }
}
