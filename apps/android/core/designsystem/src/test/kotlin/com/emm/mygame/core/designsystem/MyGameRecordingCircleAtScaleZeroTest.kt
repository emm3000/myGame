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
import com.emm.mygame.core.designsystem.control.MyGameRecordingCircle
import com.emm.mygame.core.designsystem.control.RECORDING_CIRCLE
import com.emm.mygame.core.designsystem.control.RECORDING_CIRCLE_RADIUS
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import com.emm.mygame.core.designsystem.theme.lightColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MyGameRecordingCircleAtScaleZeroTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule(ComposeUiTestConfig(effectContext = scaledToZero))

    private fun drawCircle() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyGameTheme {
                Box(modifier = Modifier.background(MyGameTheme.colors.surface)) {
                    MyGameRecordingCircle(tint = MyGameTheme.colors.ink)
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `holds the circle still at a radius of 5 at animator scale 0`() {
        drawCircle()

        val samples: List<Float> = (1..SAMPLES).map {
            composeRule.mainClock.advanceTimeBy(MyGameTransitions.STAGGER_MILLIS.toLong())
            composeRule.onNodeWithTag(RECORDING_CIRCLE).fetchSemanticsNode().config[RECORDING_CIRCLE_RADIUS]
        }

        assertEquals(List(SAMPLES) { 5f }, samples)
    }

    @Test
    fun `fills the circle in the label's ink at animator scale 0`() {
        drawCircle()

        val pixels: PixelMap = composeRule.onRoot().captureToImage().toPixelMap()
        val unit: Float = pixels.width / VIEWPORT

        val inkAcross: List<Boolean> = acrossX.map { x: Float ->
            pixels[(x * unit).toInt(), pixels.height / 2] == lightColors.ink
        }
        assertEquals(listOf(false, true, true, true, false), inkAcross)
    }

    private companion object {
        const val SAMPLES: Int = 4
        const val VIEWPORT: Float = 24f
        val acrossX: List<Float> = listOf(5f, 8f, 12f, 15f, 19f)
        val scaledToZero: MotionDurationScale = object : MotionDurationScale {
            override val scaleFactor: Float = 0f
        }
    }
}
