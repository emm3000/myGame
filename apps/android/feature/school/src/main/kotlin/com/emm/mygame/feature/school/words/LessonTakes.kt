package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.ui.wholeSecondsOf
import com.emm.mygame.feature.school.words.LessonWordsUiState.Recorder
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class LessonTakes(
    private val recorder: PhoneRecorder,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val state: StateFlow<LessonWordsUiState>,
    private val draw: (Recorder) -> Unit,
) {

    private var heldFrames: Set<String> = emptySet()

    private var take: Take? = null

    val isStarting: Boolean
        get() = take?.isStarting == true

    fun holds(frame: String): Boolean = frame in heldFrames

    suspend fun readShown(onTakeFound: () -> Unit) {
        state.map(::shownFrameOf).distinctUntilChanged().filterNotNull().collectLatest { frame: String ->
            if (!recorder.holdsTake(frame)) return@collectLatest
            heldFrames += frame
            onTakeFound()
        }
    }

    fun record() {
        if (isStarting) return
        val frame: String = shownFrameOf(state.value) ?: return draw(Recorder.Ready)
        val started = Take(frame)
        take = started
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val isRecording: Boolean = recorder.record(frame, onEnded = { if (take === started) stop() })
            if (take === started) answerStart(started, isRecording)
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

    private fun answerStart(started: Take, isRecording: Boolean) {
        if (started.frame != shownFrameOf(state.value)) return drop()
        if (!isRecording) {
            take = null
            return draw(Recorder.Ready)
        }
        started.counting = scope.launch(start = CoroutineStart.UNDISPATCHED) { countDown() }
    }

    private suspend fun countDown() {
        val endsAt: Instant = clock.now() + PhoneRecorder.longestTake
        var left: Duration = PhoneRecorder.longestTake
        while (left > Duration.ZERO) {
            val drawn: Duration = wholeSecondsOf(left).seconds
            draw(Recorder.Recording(drawn))
            delay(left - drawn + 1.seconds)
            left = (endsAt - clock.now()).coerceIn(Duration.ZERO, PhoneRecorder.longestTake)
        }
        draw(Recorder.Recording(Duration.ZERO))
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
            if (recorder.stop()) heldFrames += ended.frame
            draw(Recorder.Ready)
        }
    }

    private class Take(val frame: String) {

        var counting: Job? = null

        val isStarting: Boolean
            get() = counting == null
    }
}

private fun shownFrameOf(state: LessonWordsUiState): String? = (state as? LessonWordsUiState.Reading)?.word?.frameText()
