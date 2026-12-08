package com.emm.mygame.core.designsystem

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.emm.mygame.core.designsystem.control.MyGameRecordingCircle
import com.emm.mygame.core.designsystem.control.RECORDING_CIRCLE
import com.emm.mygame.core.designsystem.control.RECORDING_CIRCLE_RADIUS
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameRecordingCircleTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private fun radius(): Float =
        composeRule.onNodeWithTag(RECORDING_CIRCLE).fetchSemanticsNode().config[RECORDING_CIRCLE_RADIUS]

    private fun drawCircle() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyGameTheme {
                MyGameRecordingCircle(tint = MyGameTheme.colors.ink)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `swells the circle from a radius of 5 to 1,25 times it at the working dots' peak`() {
        drawCircle()
        val resting: Float = radius()

        composeRule.mainClock.advanceTimeBy(MyGameTransitions.CALM_MILLIS.toLong())

        assertEquals(RESTING_RADIUS, resting, TOLERANCE)
        assertEquals(PEAK_RADIUS, radius(), TOLERANCE)
    }

    @Test
    fun `swells the circle again when the working dots' wave starts over`() {
        drawCircle()

        composeRule.mainClock.advanceTimeBy(WAVE_MILLIS + MyGameTransitions.CALM_MILLIS)

        assertEquals(PEAK_RADIUS, radius(), TOLERANCE)
    }

    private companion object {
        const val WAVE_MILLIS: Long = 1_120
        const val RESTING_RADIUS: Float = 5f
        const val PEAK_RADIUS: Float = 6.25f
        const val TOLERANCE: Float = 0.05f
    }
}
