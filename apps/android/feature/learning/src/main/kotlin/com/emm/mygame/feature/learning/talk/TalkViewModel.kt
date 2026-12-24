package com.emm.mygame.feature.learning.talk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TalkTakes
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class TalkViewModel(
    private val talks: FinishedTalks,
    private val recorder: PhoneRecorder,
    private val takes: TalkTakes,
    private val clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<TalkUiState> = MutableStateFlow(TalkUiState.Opening)
    val state: StateFlow<TalkUiState> = _state.asStateFlow()

    private val _effects: Channel<TalkEffect> = Channel(Channel.BUFFERED)
    val effects: Flow<TalkEffect> = _effects.receiveAsFlow()

    private val recording = TalkRecording(
        recorder = recorder,
        takes = takes,
        scope = viewModelScope,
        clock = clock,
        onCount = { left: Duration -> drawTaking { taking -> taking.copy(recorder = Recorder.Recording(left)) } },
        onKept = ::keep,
        onLost = ::lose,
    )

    private var played: PhoneSound? = null

    private var rebuilding: Job? = null

    init {
        takes.deleteUnfinished()
        viewModelScope.launch {
            val next: TalkTask = talks.nextTask()
            _state.value = openingOf(next, takes.lastOf(next))
        }
        viewModelScope.launch {
            recorder.isSounding.collect { isSounding -> drawEnded { ended -> ended.copy(isSounding = isSounding) } }
        }
    }

    fun onIntent(intent: TalkIntent) {
        when (intent) {
            TalkIntent.ScreenShown -> show()
            TalkIntent.ScreenHidden -> hide()
            TalkIntent.ScreenRebuilding -> awaitRebuiltScreen()
            TalkIntent.SomethingElseTapped ->
                drawUnstarted { taking -> taking.copy(isPickingTask = !taking.isPickingTask) }
            is TalkIntent.TaskTapped -> pick(intent.task)
            TalkIntent.LastTalkTapped -> openLast()
            TalkIntent.RecordTapped -> tapRecord()
            is TalkIntent.RecordAnswered -> answerAsk(intent.isGranted)
            TalkIntent.StopTapped -> recording.stop()
            TalkIntent.RecordSettingsTapped -> _effects.trySend(TalkEffect.OpenRecordSettings)
            TalkIntent.CloseTapped -> close()
            TalkIntent.LeaveTapped, TalkIntent.DoneTapped -> _effects.trySend(TalkEffect.Left)
            TalkIntent.StayTapped -> drawTaking { taking -> taking.copy(isAskingToLeave = false) }
            is TalkIntent.PlayTapped -> play(intent.place)
            TalkIntent.DeleteTapped -> drawEnded { ended -> ended.copy(isAskingToDelete = true) }
            TalkIntent.KeepTapped -> drawEnded { ended -> ended.copy(isAskingToDelete = false) }
            TalkIntent.DeleteConfirmed -> deleteKept()
        }
    }

    override fun onCleared() {
        played?.stopIfLatest()
        takes.deleteUnfinished()
    }

    private fun show() {
        rebuilding?.cancel()
        if (!recorder.isAllowed) return
        drawTaking { taking ->
            val isWaitingForMicrophone: Boolean =
                taking.recorder == Recorder.Denied || taking.recorder == Recorder.Asking
            if (isWaitingForMicrophone) taking.copy(recorder = Recorder.Ready) else taking
        }
    }

    private fun awaitRebuiltScreen() {
        rebuilding = viewModelScope.launch {
            delay(longestRebuild)
            hide()
        }
    }

    private fun hide() {
        played?.stopIfLatest()
        recording.cut()
    }

    private fun pick(task: TalkTask) {
        if (recording.isRunning) return
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            val last: KeptTalk? = takes.lastOf(task)
            drawUnstarted { taking -> taking.copy(task = task, lost = null, isPickingTask = false, last = last) }
        }
    }

    private fun openLast() {
        drawUnstarted { taking -> taking.last?.let { last: KeptTalk -> endOf(taking.task, last) } ?: taking }
    }

    private fun tapRecord() {
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        if (recording.isRunning || taking.recorder != Recorder.Ready) return
        if (!recorder.isAllowed) {
            drawTaking { asked -> asked.copy(recorder = Recorder.Asking) }
            _effects.trySend(TalkEffect.AskToRecord)
            return
        }
        drawTaking { drawn -> drawn.copy(lost = null, isPickingTask = false) }
        recording.start(TakeName.OfTalk(taking.task, taking.place), isTalkStarted = taking.hasKeptTake)
    }

    private fun answerAsk(isGranted: Boolean) {
        drawTaking { taking ->
            if (taking.recorder != Recorder.Asking) return@drawTaking taking
            taking.copy(recorder = if (isGranted) Recorder.Ready else Recorder.Denied)
        }
    }

    private fun lose(lost: LostTake) {
        drawTaking { taking -> taking.copy(recorder = Recorder.Ready, lost = lost) }
    }

    private fun keep(name: TakeName.OfTalk, length: Duration) {
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        if (name.place == TalkPlace.Last) return finish(name.task, taking.keptLengths.first(), length)
        _state.value = taking.copy(keptLengths = taking.keptLengths + length, recorder = Recorder.Ready)
    }

    private fun finish(task: TalkTask, firstLength: Duration, lastLength: Duration) {
        val talk = KeptTalk(finishedAt = clock.now(), firstLength = firstLength, lastLength = lastLength)
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (!takes.keep(task, talk.finishedAt)) {
                takes.delete(TakeName.OfTalk(task, TalkPlace.Last))
                return@launch lose(LostTake.Cut)
            }
            talks.add(task, talk.finishedAt)
            _state.value = endOf(task, talk)
        }
    }

    private fun play(place: TalkPlace) {
        val ended: TalkUiState.Ended = _state.value as? TalkUiState.Ended ?: return
        played?.stopIfLatest()
        if (ended.sounding == place) return
        drawEnded { drawn -> drawn.copy(asked = place) }
        played = recorder.play(TakeName.OfKeptTalk(ended.task, place))
    }

    private fun deleteKept() {
        val ended: TalkUiState.Ended = _state.value as? TalkUiState.Ended ?: return
        takes.deleteKept(ended.task)
        _effects.trySend(TalkEffect.Left)
    }

    private fun close() {
        val taking: TalkUiState.Taking? = _state.value as? TalkUiState.Taking
        if (taking == null || !taking.hasKeptTake) {
            _effects.trySend(TalkEffect.Left)
            return
        }
        drawTaking { drawn -> drawn.copy(isAskingToLeave = true) }
    }

    private fun drawTaking(change: (TalkUiState.Taking) -> TalkUiState.Taking) {
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        _state.value = change(taking)
    }

    private fun drawUnstarted(change: (TalkUiState.Taking) -> TalkUiState) {
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        if (!recording.isRunning && taking.isBeforeFirstTake) _state.value = change(taking)
    }

    private fun drawEnded(change: (TalkUiState.Ended) -> TalkUiState.Ended) {
        val ended: TalkUiState.Ended = _state.value as? TalkUiState.Ended ?: return
        _state.value = change(ended)
    }
}

private val longestRebuild: Duration = 2.seconds

private fun openingOf(task: TalkTask, last: KeptTalk?): TalkUiState.Taking = TalkUiState.Taking(
    task = task,
    keptLengths = emptyList(),
    recorder = Recorder.Ready,
    lost = null,
    isAskingToLeave = false,
    isPickingTask = false,
    last = last,
)

private fun endOf(task: TalkTask, talk: KeptTalk): TalkUiState.Ended = TalkUiState.Ended(
    task = task,
    firstLength = talk.firstLength,
    lastLength = talk.lastLength,
    asked = null,
    isSounding = false,
    isAskingToDelete = false,
)
