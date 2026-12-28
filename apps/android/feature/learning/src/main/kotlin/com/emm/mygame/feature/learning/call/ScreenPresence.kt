package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.voice.RealCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ScreenPresence(
    private val scope: CoroutineScope,
    private val realCall: RealCall,
    private val onHidden: () -> Unit,
) {

    private var isHidden: Boolean = false

    val isFreeToHear: Boolean
        get() = !isHidden && !realCall.isGoingOn

    private var rebuilding: Job? = null

    fun show() {
        rebuilding?.cancel()
        isHidden = false
    }

    fun hide() {
        isHidden = true
        onHidden()
    }

    fun awaitRebuiltScreen() {
        rebuilding = scope.launch {
            delay(longestRebuild)
            hide()
        }
    }
}

private val longestRebuild: Duration = 2.seconds
