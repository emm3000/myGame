package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.delay

@Composable
internal fun Modifier.ignoringADoubleTap(): Modifier {
    var isDoubleTapOver: Boolean by remember { mutableStateOf(false) }
    val doubleTapMillis: Long = LocalViewConfiguration.current.doubleTapTimeoutMillis
    LaunchedEffect(Unit) {
        withFrameNanos {}
        delay(doubleTapMillis)
        isDoubleTapOver = true
    }
    return if (isDoubleTapOver) this else pointerInput(Unit) { ignoreTouches() }
}

private suspend fun PointerInputScope.ignoreTouches() {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes
                .filter(PointerInputChange::changedToDown)
                .forEach(PointerInputChange::consume)
        }
    }
}
