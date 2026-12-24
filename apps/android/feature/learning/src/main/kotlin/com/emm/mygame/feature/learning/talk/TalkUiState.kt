package com.emm.mygame.feature.learning.talk

import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Duration

sealed interface TalkUiState {

    data object Opening : TalkUiState

    data class Taking(
        val task: TalkTask,
        val keptLengths: List<Duration>,
        val recorder: Recorder,
        val lost: LostTake?,
        val isAskingToLeave: Boolean,
        val isPickingTask: Boolean,
    ) : TalkUiState {

        val place: TalkPlace
            get() = TalkPlace.entries[keptLengths.size]

        val hasKeptTake: Boolean
            get() = keptLengths.isNotEmpty()

        val isRecording: Boolean
            get() = recorder is Recorder.Recording

        val isBeforeFirstTake: Boolean
            get() = !hasKeptTake && !isRecording
    }

    data class Ended(
        val task: TalkTask,
        val firstLength: Duration,
        val lastLength: Duration,
        val asked: TalkPlace?,
        val isSounding: Boolean,
    ) : TalkUiState {

        val sounding: TalkPlace?
            get() = asked.takeIf { isSounding }
    }

    enum class LostTake {
        TooShort,
        Cut,
        MicrophoneBusy,
        NoRoom,
    }
}
