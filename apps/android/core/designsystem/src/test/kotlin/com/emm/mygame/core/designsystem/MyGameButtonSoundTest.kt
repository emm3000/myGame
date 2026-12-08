package com.emm.mygame.core.designsystem

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.mygame.core.designsystem.control.MyGameButtonSound
import com.emm.mygame.core.designsystem.control.MyGameButtonSound.Mark
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.OUTLINED_PILL
import com.emm.mygame.core.designsystem.control.RECORDING_CIRCLE
import com.emm.mygame.core.designsystem.control.RECORDING_TIME_LEFT
import com.emm.mygame.core.designsystem.control.SOUNDING_BARS
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val LARGEST: Float = 2.0f

private val narrowScreen: Dp = 320.dp

private val buttonWidth: Dp = narrowScreen - MyGameSpacing.step5 * 2

@RunWith(RobolectricTestRunner::class)
class MyGameButtonSoundTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isRunning: Boolean by mutableStateOf(false)

    private var inputModes: InputModeManager? = null

    private fun show(label: String, soundingLabel: String, mark: Mark = Mark.Sounding) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            inputModes = LocalInputModeManager.current
            val configuration = Configuration(LocalConfiguration.current)
            configuration.fontScale = LARGEST
            val context: Context = LocalContext.current.createConfigurationContext(configuration)
            CompositionLocalProvider(LocalDensity provides Density(context)) {
                MyGameTheme {
                    Box(modifier = Modifier.width(buttonWidth)) { SoundButton(label, soundingLabel, mark) }
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    @Composable
    private fun SoundButton(label: String, soundingLabel: String, mark: Mark) {
        MyGameOutlinedButton(
            label = labelOf(label),
            isBusy = false,
            busyDescription = labelOf("Waiting"),
            onClick = {},
            sound = MyGameButtonSound(label = labelOf(soundingLabel), isRunning = isRunning, mark = mark),
        )
    }

    private fun labelOf(text: String): MyGameLabel = MyGameLabel(text = text, translation = null)

    @OptIn(ExperimentalComposeUiApi::class)
    private fun focusWithKeyboard() {
        composeRule.runOnIdle { inputModes?.requestInputMode(InputMode.Keyboard) }
        composeRule.onNodeWithTag(OUTLINED_PILL).requestFocus()
    }

    private fun turnSoundOn() {
        isRunning = true
        composeRule.waitForIdle()
        repeat(times = 3) { composeRule.mainClock.advanceTimeByFrame() }
    }

    private fun boundsOfButton(): DpRect = composeRule.onNodeWithTag(OUTLINED_PILL).getBoundsInRoot()

    private fun spokenOfButton(): List<Any?> {
        val spoken: SemanticsConfiguration = composeRule.onNodeWithTag(OUTLINED_PILL).fetchSemanticsNode().config
        return listOf(
            spoken.getOrNull(SemanticsProperties.Text)?.map(AnnotatedString::text),
            spoken.getOrNull(SemanticsProperties.ContentDescription),
            spoken.getOrNull(SemanticsProperties.StateDescription),
            spoken.getOrNull(SemanticsProperties.LiveRegion),
        )
    }

    private fun assertSameSize(label: String, soundingLabel: String, mark: Mark = Mark.Sounding) {
        show(label, soundingLabel, mark)
        val atRest: DpRect = boundsOfButton()

        turnSoundOn()

        val markTag: String = if (mark == Mark.Sounding) SOUNDING_BARS else RECORDING_CIRCLE
        composeRule.onNodeWithTag(markTag, useUnmergedTree = true).assertExists()
        assertEquals(atRest, boundsOfButton())
    }

    @Test
    fun `Listen keeps its size while it sounds at 320 dp and the largest font in English`() {
        assertSameSize(label = "Listen", soundingLabel = "Stop")
    }

    @Test
    fun `Listen keeps its size while it sounds at 320 dp and the largest font in Spanish`() {
        assertSameSize(label = "Escuchar", soundingLabel = "Detener")
    }

    @Test
    fun `Play yours keeps its size while it sounds at 320 dp and the largest font in English`() {
        assertSameSize(label = "Play yours", soundingLabel = "Stop")
    }

    @Test
    fun `Play yours keeps its size while it sounds at 320 dp and the largest font in Spanish`() {
        assertSameSize(label = "Escuchar la tuya", soundingLabel = "Detener")
    }

    @Test
    fun `Record keeps its size while it records at 320 dp and the largest font in English`() {
        assertSameSize(label = "Record", soundingLabel = "Stop", mark = Mark.Recording(timeLeft = "0:15"))
    }

    @Test
    fun `Record keeps its size while it records at 320 dp and the largest font in Spanish`() {
        assertSameSize(label = "Grabar", soundingLabel = "Detener", mark = Mark.Recording(timeLeft = "0:15"))
    }

    @Test
    fun `a label that wraps beside the time left keeps the button's size at rest`() {
        assertSameSize(
            label = "Record",
            soundingLabel = "Stop the take now",
            mark = Mark.Recording(timeLeft = "0:15"),
        )
    }

    @Test
    fun `the time left stays on one line beside a label that wraps`() {
        show(label = "Record", soundingLabel = "Stop the take now", mark = Mark.Recording(timeLeft = "0:15"))

        turnSoundOn()

        val timeLeft: DpRect = composeRule.onNodeWithTag(RECORDING_TIME_LEFT, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the time left is ${timeLeft.width} by ${timeLeft.height}", timeLeft.width > timeLeft.height)
    }

    @Test
    fun `a label that wraps at rest keeps the button's size while it sounds`() {
        assertSameSize(label = "Listen to the word and its frame", soundingLabel = "Stop")
    }

    @Test
    fun `a sounding label that wraps keeps the button's size at rest`() {
        assertSameSize(label = "Listen", soundingLabel = "Stop the voice that is speaking now")
    }

    @Test
    fun `the screen reader hears the sounding label alone, never the mark`() {
        show(label = "Listen", soundingLabel = "Stop")

        turnSoundOn()

        assertEquals(listOf(listOf("Stop"), null, null, null), spokenOfButton())
    }

    @Test
    fun `the screen reader hears Stop alone while it records, never the mark or the time left`() {
        show(label = "Record", soundingLabel = "Stop", mark = Mark.Recording(timeLeft = "0:15"))

        turnSoundOn()

        assertEquals(listOf(listOf("Stop"), null, null, null), spokenOfButton())
    }

    @Test
    fun `the screen reader hears the resting label alone while nothing sounds`() {
        show(label = "Listen", soundingLabel = "Stop")

        assertEquals(listOf(listOf("Listen"), null, null, null), spokenOfButton())
    }

    @Test
    fun `the button keeps its focus when its sound starts`() {
        show(label = "Listen", soundingLabel = "Stop")
        focusWithKeyboard()

        turnSoundOn()

        composeRule.onNodeWithTag(OUTLINED_PILL).assertIsFocused()
    }
}
