package com.emm.mygame.core.designsystem.theme

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import kotlin.math.abs

private const val SWELL_MILLIS: Int = MyGameTransitions.CALM_MILLIS * 2

@Composable
internal fun rememberWaveSwells(count: Int): List<Float>? {
    val isStill: Boolean = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
    if (isStill) return null
    val loopMillis: Int = MyGameTransitions.STAGGER_MILLIS * count + SWELL_MILLIS
    val waveMillis: Float by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = loopMillis.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = loopMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave millis",
    )
    return List(count) { index: Int -> swellOf(waveMillis = waveMillis, index = index) }
}

private fun swellOf(waveMillis: Float, index: Int): Float {
    val sinceStart: Float = waveMillis - index * MyGameTransitions.STAGGER_MILLIS
    if (sinceStart < 0f || sinceStart > SWELL_MILLIS) return 0f
    val towardPeak: Float = 1f - abs(sinceStart - MyGameTransitions.CALM_MILLIS) / MyGameTransitions.CALM_MILLIS
    return EaseInOut.transform(towardPeak)
}
