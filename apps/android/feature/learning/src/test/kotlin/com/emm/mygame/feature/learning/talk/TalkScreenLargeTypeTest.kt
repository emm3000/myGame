package com.emm.mygame.feature.learning.talk

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
class TalkScreenLargeTypeTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val ready: TalkUiState.Taking = TalkUiState.Taking(
        task = TalkTask.Help,
        keptLengths = emptyList(),
        recorder = Recorder.Ready,
        lost = null,
        isAskingToLeave = false,
        isPickingTask = false,
        last = null,
    )

    @Test
    fun `Record and the take it starts are in sight as the page opens`() {
        draw(ready)

        assertEquals(listOf(true, true), inSight("Toma 1 de 3. Tienes 60 segundos.", "Grabar"))
    }

    @Test
    fun `the line of a lost take is in sight with Record`() {
        draw(ready.copy(lost = TalkUiState.LostTake.Cut))

        assertEquals(listOf(true, true), inSight("La toma se cortó y no se guardó. Dila otra vez.", "Grabar"))
    }

    @Test
    fun `the line of a busy microphone is in sight with Record`() {
        draw(ready.copy(lost = TalkUiState.LostTake.MicrophoneBusy))

        assertEquals(
            listOf(true, true),
            inSight("Una llamada u otra app está usando el micrófono. Inténtalo cuando quede libre.", "Grabar"),
        )
    }

    @Test
    fun `the line of a phone with no room is in sight with Record`() {
        draw(ready.copy(lost = TalkUiState.LostTake.NoRoom))

        assertEquals(
            listOf(true, true),
            inSight("No hay espacio en tu teléfono para grabar. Libera espacio e inténtalo de nuevo.", "Grabar"),
        )
    }

    private fun inSight(vararg lines: String): List<Boolean> =
        lines.map { line: String -> composeRule.onNode(hasText(line)).isDisplayed() }

    private fun draw(state: TalkUiState) {
        composeRule.setContent {
            MyGameTheme {
                ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Scaffold)) {
                    TalkScreen(state = state, onIntent = {})
                }
            }
        }
    }
}
