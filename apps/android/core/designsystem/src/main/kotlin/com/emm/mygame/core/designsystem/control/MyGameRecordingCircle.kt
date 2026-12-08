package com.emm.mygame.core.designsystem.control

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

const val RECORDING_CIRCLE: String = "RECORDING_CIRCLE"

val RECORDING_CIRCLE_RADIUS: SemanticsPropertyKey<Float> = SemanticsPropertyKey("RECORDING_CIRCLE_RADIUS")

private var SemanticsPropertyReceiver.recordingCircleRadius: Float by RECORDING_CIRCLE_RADIUS

private const val VIEWPORT: Float = 24f

private const val RESTING_RADIUS: Float = 5f

private const val PEAK_RADIUS: Float = RESTING_RADIUS * 1.25f

@Composable
fun MyGameRecordingCircle(tint: Color, modifier: Modifier = Modifier) {
    val swell: Float = rememberWaveSwells(WORKING_DOT_COUNT)?.first() ?: 0f
    val radius: Float = RESTING_RADIUS + (PEAK_RADIUS - RESTING_RADIUS) * swell
    Canvas(
        modifier = modifier
            .size(MyGameSizes.icon)
            .clearAndSetSemantics {
                testTag = RECORDING_CIRCLE
                recordingCircleRadius = radius
            },
    ) {
        drawCircle(color = tint, radius = radius * size.width / VIEWPORT)
    }
}

@PreviewMyGame
@Composable
private fun MyGameRecordingCirclePreview() {
    MyGamePreviewSurface {
        MyGameRecordingCircle(tint = MyGameTheme.colors.ink)
    }
}
