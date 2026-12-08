package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.feature.school.words.LessonWordsUiState.Recorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class LessonTakes(
    private val recorder: PhoneRecorder,
    private val scope: CoroutineScope,
    private val state: StateFlow<LessonWordsUiState>,
    private val draw: (Recorder) -> Unit,
) {

    private var heldFrames: Set<String> = emptySet()

    private var take: Take? = null

    val isStarting: Boolean
        get() = take is Take.Starting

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
        val starting = Take.Starting(frame)
        take = starting
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            val isRecording: Boolean = recorder.record(frame, onLongestReached = ::stop)
            if (take === starting) answerStart(starting, isRecording)
        }
    }

    fun stop() {
        when (val ended: Take = take ?: return) {
            is Take.Starting -> drop()
            is Take.Recording -> keep(ended)
        }
    }

    private fun answerStart(starting: Take.Starting, isRecording: Boolean) {
        if (starting.frame != shownFrameOf(state.value)) return drop()
        take = if (isRecording) Take.Recording(starting.frame) else null
        draw(if (isRecording) Recorder.Recording else Recorder.Ready)
    }

    private fun drop() {
        take = null
        recorder.dropTake()
        draw(Recorder.Ready)
    }

    private fun keep(ended: Take.Recording) {
        take = null
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (recorder.stop()) heldFrames += ended.frame
            draw(Recorder.Ready)
        }
    }

    private sealed interface Take {

        class Starting(val frame: String) : Take

        class Recording(val frame: String) : Take
    }
}

private fun shownFrameOf(state: LessonWordsUiState): String? = (state as? LessonWordsUiState.Reading)?.word?.frameText()
