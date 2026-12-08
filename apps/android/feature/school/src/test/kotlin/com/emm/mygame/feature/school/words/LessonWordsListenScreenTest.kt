package com.emm.mygame.feature.school.words

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.town.LessonName
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonWordsListenScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<LessonWordsIntent> = mutableListOf()

    private val listenable: LessonWordsUiState.Reading = LessonWordsUiState.Reading(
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

    private val voiceless: LessonWordsUiState.Reading = listenable.copy(canListen = false)

    private fun draw(state: LessonWordsUiState) {
        composeRule.setContent {
            MyGameTheme {
                LessonWordsScreen(
                    state = state,
                    onIntent = { intent: LessonWordsIntent -> intents += intent },
                    onWayOn = {},
                    onDone = {},
                )
            }
        }
    }

    @Test
    fun `tapping Listen asks to hear the word`() {
        draw(listenable)

        composeRule.onNodeWithText("Escuchar").performClick()

        assertEquals(listOf(LessonWordsIntent.ListenTapped), intents)
    }

    @Test
    fun `draws why Listen is blocked when the phone cannot speak US English`() {
        draw(voiceless)

        composeRule
            .onNodeWithText("Townword no puede usar una voz de inglés de Estados Unidos en tu teléfono ahora mismo.")
            .assertExists()
    }
}
