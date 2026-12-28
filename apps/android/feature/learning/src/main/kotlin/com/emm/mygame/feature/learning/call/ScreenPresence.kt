package com.emm.mygame.feature.learning.call

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ScreenPresence(private val scope: CoroutineScope, private val onHidden: () -> Unit) {

    var isHidden: Boolean = false
        private set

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
