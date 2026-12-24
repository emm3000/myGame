package com.emm.mygame.core.ui.voice

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal val longestFrameTake: Duration = 15.seconds

internal class FrameTakes(
    private val recorder: PhoneRecorder,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val draw: (Recorder) -> Unit,
) {

    private var heldFrames: Set<String> = emptySet()

    private var take: Take? = null

    val isStarting: Boolean
        get() = take?.isStarting == true

    fun holds(frame: String): Boolean = frame in heldFrames

    fun find(frame: String, onTakeFound: () -> Unit) {
        scope.launch {
            if (!recorder.holdsTake(TakeName.OfFrame(frame))) return@launch
            heldFrames += frame
            onTakeFound()
        }
    }

    fun record(frame: String) {
        if (isStarting) return
        val started = Take(frame)
        take = started
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val onEnded: () -> Unit = { if (take === started) stop() }
            val start: TakeStart = recorder.record(TakeName.OfFrame(frame), longestFrameTake, onEnded)
            if (take === started) answerStart(started, start)
        }
    }

    fun stop() {
        val ended: Take = take ?: return
        if (ended.isStarting) drop() else keep(ended)
    }

    suspend fun closeMicrophone() {
        stop()
        recorder.dropTake()
    }

    private fun answerStart(started: Take, start: TakeStart) {
        if (start != TakeStart.Started) {
            take = null
            return draw(Recorder.Ready)
        }
        started.counting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            countDownTake(longestFrameTake, clock) { left: Duration -> draw(Recorder.Recording(left)) }
        }
    }

    private fun drop() {
        take = null
        scope.launch(start = CoroutineStart.UNDISPATCHED) { recorder.dropTake() }
        draw(Recorder.Ready)
    }

    private fun keep(ended: Take) {
        take = null
        ended.counting?.cancel()
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (recorder.stop() is TakeEnd.Kept) heldFrames += ended.frame
            draw(Recorder.Ready)
        }
    }

    private class Take(val frame: String) {

        var counting: Job? = null

        val isStarting: Boolean
            get() = counting == null
    }
}
