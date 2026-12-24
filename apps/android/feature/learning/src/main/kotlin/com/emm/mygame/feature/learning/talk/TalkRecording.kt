package com.emm.mygame.feature.learning.talk

import com.emm.mygame.core.model.learning.talk.LEAST_FREE_BYTES_FOR_TALK
import com.emm.mygame.core.model.learning.talk.shortestTalkTake
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import com.emm.mygame.core.model.voice.TalkTakes
import com.emm.mygame.core.ui.voice.countDownTake
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration

internal class TalkRecording(
    private val recorder: PhoneRecorder,
    private val takes: TalkTakes,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val onCount: (left: Duration) -> Unit,
    private val onKept: (TakeName.OfTalk, Duration) -> Unit,
    private val onLost: (LostTake) -> Unit,
) {

    private var running: RunningTake? = null

    val isRunning: Boolean
        get() = running != null

    fun start(name: TakeName.OfTalk, isTalkStarted: Boolean) {
        val started = RunningTake(name)
        running = started
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val refusal: LostTake? = refusalOf(started, isTalkStarted)
            if (running !== started || started.isEnding) return@launch
            if (refusal != null) return@launch lose(refusal)
            started.counting = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                countDownTake(name.place.longest, clock, onCount)
            }
        }
    }

    fun stop() {
        running?.let(::end)
    }

    fun cut() {
        val cut: RunningTake = running ?: return
        if (cut.isEnding) return
        scope.launch(start = CoroutineStart.UNDISPATCHED) { recorder.dropTake() }
        lose(LostTake.Cut)
    }

    private suspend fun refusalOf(started: RunningTake, isTalkStarted: Boolean): LostTake? {
        if (!isTalkStarted && !hasRoom()) return LostTake.NoRoom
        if (running !== started) return LostTake.Cut
        return when (recorder.record(started.name, started.name.place.longest, onEnded = { end(started) })) {
            TakeStart.Started -> null
            TakeStart.MicrophoneBusy -> LostTake.MicrophoneBusy
            TakeStart.Failed -> if (hasRoom()) LostTake.Cut else LostTake.NoRoom
        }
    }

    private suspend fun hasRoom(): Boolean = recorder.freeBytes() >= LEAST_FREE_BYTES_FOR_TALK

    private fun end(ended: RunningTake) {
        if (running !== ended || ended.isEnding) return
        ended.isEnding = true
        ended.counting?.cancel()
        scope.launch(start = CoroutineStart.UNDISPATCHED) { answer(ended.name, recorder.stop()) }
    }

    private fun answer(name: TakeName.OfTalk, end: TakeEnd) {
        when {
            end !is TakeEnd.Kept -> lose(LostTake.Cut)
            end.length < shortestTalkTake -> {
                takes.delete(name)
                lose(LostTake.TooShort)
            }
            else -> {
                running = null
                onKept(name, end.length)
            }
        }
    }

    private fun lose(lost: LostTake) {
        running?.counting?.cancel()
        running = null
        onLost(lost)
    }

    private class RunningTake(val name: TakeName.OfTalk) {

        var counting: Job? = null

        var isEnding: Boolean = false
    }
}
