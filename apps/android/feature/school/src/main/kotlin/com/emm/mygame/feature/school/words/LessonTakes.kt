package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.voice.PhoneRecorder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

internal class LessonTakes(private val recorder: PhoneRecorder) {

    private var heldFrames: Set<String> = emptySet()

    private var recordingFrame: String? = null

    fun holds(frame: String): Boolean = frame in heldFrames

    suspend fun readShown(state: Flow<LessonWordsUiState>, onTakeFound: () -> Unit) {
        state.map(::shownFrameOf).distinctUntilChanged().filterNotNull().collectLatest { frame: String ->
            if (!recorder.holdsTake(frame)) return@collectLatest
            heldFrames += frame
            onTakeFound()
        }
    }

    fun record(frame: String, onLongestReached: () -> Unit): Boolean {
        val isRecording: Boolean = recorder.record(frame, onLongestReached)
        recordingFrame = frame.takeIf { isRecording }
        return isRecording
    }

    fun stop() {
        val frame: String = recordingFrame ?: return
        recordingFrame = null
        if (recorder.stop()) heldFrames += frame
    }
}

private fun shownFrameOf(state: LessonWordsUiState): String? = (state as? LessonWordsUiState.Reading)?.word?.frameText()
