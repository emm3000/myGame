package com.emm.mygame.core.designsystem

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.emm.mygame.core.designsystem.control.MyGameSoundingBars
import com.emm.mygame.core.designsystem.control.SOUNDING_BARS
import com.emm.mygame.core.designsystem.control.SOUNDING_BAR_HEIGHTS
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameSoundingBarsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `swells each bar to 16 high in turn, one stagger after the bar before it`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyGameTheme {
                MyGameSoundingBars(tint = MyGameTheme.colors.ink)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        val peaks: List<Float> = (0 until BARS).map { bar: Int ->
            composeRule.mainClock.advanceTimeBy(untilPeakOf(bar))
            heights()[bar]
        }

        assertEquals(List(BARS) { PEAK_HEIGHT }, peaks.map { height: Float -> Math.round(height).toFloat() })
    }

    @Test
    fun `rests each bar at 6 high before the wave reaches it`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyGameTheme {
                MyGameSoundingBars(tint = MyGameTheme.colors.ink)
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(List(BARS) { RESTING_HEIGHT }, heights())
    }

    private fun untilPeakOf(bar: Int): Long =
        (if (bar == 0) MyGameTransitions.CALM_MILLIS else MyGameTransitions.STAGGER_MILLIS).toLong()

    private fun heights(): List<Float> =
        composeRule.onNodeWithTag(SOUNDING_BARS).fetchSemanticsNode().config[SOUNDING_BAR_HEIGHTS]

    private companion object {
        const val BARS: Int = 3
        const val PEAK_HEIGHT: Float = 16f
        const val RESTING_HEIGHT: Float = 6f
    }
}
