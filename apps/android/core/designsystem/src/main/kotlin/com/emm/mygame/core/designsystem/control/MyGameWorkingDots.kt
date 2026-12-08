package com.emm.mygame.core.designsystem.control

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTransitions
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.designsystem.theme.rememberWaveSwells

const val WORKING_DOTS: String = "WORKING_DOTS"

val WORKING_DOT_ALPHAS: SemanticsPropertyKey<List<Float>> = SemanticsPropertyKey("WORKING_DOT_ALPHAS")

private var SemanticsPropertyReceiver.workingDotAlphas: List<Float> by WORKING_DOT_ALPHAS

val WORKING_DOT_OFFSETS: SemanticsPropertyKey<List<Dp>> = SemanticsPropertyKey("WORKING_DOT_OFFSETS")

private var SemanticsPropertyReceiver.workingDotOffsets: List<Dp> by WORKING_DOT_OFFSETS

val WORKING_DOT_SCALES: SemanticsPropertyKey<List<Float>> = SemanticsPropertyKey("WORKING_DOT_SCALES")

private var SemanticsPropertyReceiver.workingDotScales: List<Float> by WORKING_DOT_SCALES

val WORKING_DOT_TINT: SemanticsPropertyKey<Color> = SemanticsPropertyKey("WORKING_DOT_TINT")

private var SemanticsPropertyReceiver.workingDotTint: Color by WORKING_DOT_TINT

internal const val WORKING_DOT_STAGGER_MILLIS: Int = MyGameTransitions.STAGGER_MILLIS

internal const val WORKING_DOT_PEAK_MILLIS: Int = MyGameTransitions.CALM_MILLIS

internal const val WORKING_DOT_COUNT: Int = 3

private const val VIEWPORT: Float = 24f

private const val DOT_RADIUS: Float = 2.5f

private val dotCentersX: List<Float> = listOf(5f, 12f, 19f)

private const val DOT_CENTER_Y: Float = 12f

private const val RESTING_ALPHA: Float = 0.3f

private const val PEAK_ALPHA: Float = 1f

private const val RESTING_SCALE: Float = 1f

private const val PEAK_SCALE: Float = 1.25f

private val peakRise: Dp = 3.dp

private class DotPoses(val offsets: List<Dp>, val scales: List<Float>, val alphas: List<Float>)

private val stillPoses: DotPoses = DotPoses(
    offsets = List(WORKING_DOT_COUNT) { 0.dp },
    scales = List(WORKING_DOT_COUNT) { RESTING_SCALE },
    alphas = List(WORKING_DOT_COUNT) { PEAK_ALPHA },
)

@Composable
fun MyGameWorkingDots(tint: Color, modifier: Modifier = Modifier) {
    val poses: DotPoses = rememberDotPoses()
    Canvas(
        modifier = modifier
            .size(MyGameSizes.icon)
            .clearAndSetSemantics {
                testTag = WORKING_DOTS
                workingDotOffsets = poses.offsets
                workingDotScales = poses.scales
                workingDotAlphas = poses.alphas
                workingDotTint = tint
            },
    ) {
        val unit: Float = size.width / VIEWPORT
        dotCentersX.forEachIndexed { index: Int, x: Float ->
            drawCircle(
                color = tint,
                radius = DOT_RADIUS * unit * poses.scales[index],
                center = Offset(x * unit, DOT_CENTER_Y * unit + poses.offsets[index].toPx()),
                alpha = poses.alphas[index],
            )
        }
    }
}

@Composable
private fun rememberDotPoses(): DotPoses {
    val swells: List<Float> = rememberWaveSwells(WORKING_DOT_COUNT) ?: return stillPoses
    return DotPoses(
        offsets = swells.map { swell: Float -> -peakRise * swell },
        scales = swells.map { swell: Float -> RESTING_SCALE + (PEAK_SCALE - RESTING_SCALE) * swell },
        alphas = swells.map { swell: Float -> RESTING_ALPHA + (PEAK_ALPHA - RESTING_ALPHA) * swell },
    )
}

@PreviewMyGame
@Composable
private fun MyGameWorkingDotsPreview() {
    MyGamePreviewSurface {
        MyGameWorkingDots(tint = MyGameTheme.colors.ink)
    }
}
