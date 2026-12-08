package com.emm.mygame.core.designsystem.control

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.designsystem.theme.rememberWaveSwells

const val SOUNDING_BARS: String = "SOUNDING_BARS"

val SOUNDING_BAR_HEIGHTS: SemanticsPropertyKey<List<Float>> = SemanticsPropertyKey("SOUNDING_BAR_HEIGHTS")

private var SemanticsPropertyReceiver.soundingBarHeights: List<Float> by SOUNDING_BAR_HEIGHTS

private const val VIEWPORT: Float = 24f

private const val BAR_WIDTH: Float = 2f

private val barCentersX: List<Float> = listOf(6f, 12f, 18f)

private const val RESTING_HEIGHT: Float = 6f

private const val PEAK_HEIGHT: Float = 16f

private val stillHeights: List<Float> = listOf(8f, 16f, 8f)

@Composable
fun MyGameSoundingBars(tint: Color, modifier: Modifier = Modifier) {
    val heights: List<Float> = rememberWaveSwells(barCentersX.size)
        ?.map { swell: Float -> RESTING_HEIGHT + (PEAK_HEIGHT - RESTING_HEIGHT) * swell }
        ?: stillHeights
    Canvas(
        modifier = modifier
            .size(MyGameSizes.icon)
            .clearAndSetSemantics {
                testTag = SOUNDING_BARS
                soundingBarHeights = heights
            },
    ) {
        val unit: Float = size.width / VIEWPORT
        barCentersX.forEachIndexed { index: Int, x: Float ->
            drawRoundRect(
                color = tint,
                topLeft = Offset((x - BAR_WIDTH / 2) * unit, (VIEWPORT - heights[index]) / 2 * unit),
                size = Size(BAR_WIDTH * unit, heights[index] * unit),
                cornerRadius = CornerRadius(BAR_WIDTH / 2 * unit),
            )
        }
    }
}

@PreviewMyGame
@Composable
private fun MyGameSoundingBarsPreview() {
    MyGamePreviewSurface {
        MyGameSoundingBars(tint = MyGameTheme.colors.ink)
    }
}
