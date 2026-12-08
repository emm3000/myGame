package com.emm.mygame.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.emm.mygame.core.designsystem.control.MyGameSoundingBars
import com.emm.mygame.core.designsystem.control.SOUNDING_BARS
import com.emm.mygame.core.designsystem.control.SOUNDING_BAR_HEIGHTS
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import com.emm.mygame.core.designsystem.theme.lightColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameSoundingBarsAtScaleZeroTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule(ComposeUiTestConfig(effectContext = scaledToZero))

    private fun drawBars() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyGameTheme {
                Box(modifier = Modifier.background(MyGameTheme.colors.surface)) {
                    MyGameSoundingBars(tint = MyGameTheme.colors.ink)
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `holds the bars still at 8, 16 and 8 high at animator scale 0`() {
        drawBars()

        val samples: List<List<Float>> = (1..SAMPLES).map {
            composeRule.mainClock.advanceTimeBy(MyGameTransitions.STAGGER_MILLIS.toLong())
            composeRule.onNodeWithTag(SOUNDING_BARS).fetchSemanticsNode().config[SOUNDING_BAR_HEIGHTS]
        }

        assertEquals(List(SAMPLES) { listOf(8f, 16f, 8f) }, samples)
    }

    @Test
    fun `draws the three bars in the label's ink at animator scale 0`() {
        drawBars()

        val pixels: PixelMap = composeRule.onRoot().captureToImage().toPixelMap()
        val unit: Float = pixels.width / VIEWPORT

        val inkAtBars: List<Boolean> = barCentersX.map { x: Float ->
            pixels[(x * unit).toInt(), pixels.height / 2] == lightColors.ink
        }
        assertEquals(listOf(true, true, true), inkAtBars)
    }

    private companion object {
        const val SAMPLES: Int = 4
        const val VIEWPORT: Float = 24f
        val barCentersX: List<Float> = listOf(6f, 12f, 18f)
        val scaledToZero: MotionDurationScale = object : MotionDurationScale {
            override val scaleFactor: Float = 0f
        }
    }
}
