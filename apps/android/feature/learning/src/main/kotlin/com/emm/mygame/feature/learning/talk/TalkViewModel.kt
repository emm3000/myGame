package com.emm.mygame.feature.learning.talk

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.LEAST_FREE_BYTES_FOR_TALK
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.learning.talk.shortestTalkTake
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.everyTalkTake
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.core.ui.voice.countDownTake
import com.emm.mygame.feature.learning.talk.TalkUiState.LostTake
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration

class TalkViewModel(
    private val talks: FinishedTalks,
    private val recorder: PhoneRecorder,
    private val clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<TalkUiState> = MutableStateFlow(TalkUiState.Opening)
    val state: StateFlow<TalkUiState> = _state.asStateFlow()

    private val _effects: Channel<TalkEffect> = Channel(Channel.BUFFERED)
    val effects: Flow<TalkEffect> = _effects.receiveAsFlow()

    private var running: RunningTake? = null

    private var played: PhoneSound? = null

    init {
        recorder.delete(everyTalkTake)
        viewModelScope.launch { _state.value = openingOf(talks.nextTask()) }
        viewModelScope.launch {
            recorder.isSounding.collect { isSounding -> drawEnded { ended -> ended.copy(isSounding = isSounding) } }
        }
    }

    fun onIntent(intent: TalkIntent) {
        when (intent) {
            TalkIntent.ScreenShown -> show()
            TalkIntent.ScreenHidden -> hide()
            TalkIntent.SomethingElseTapped ->
                drawUnstarted { taking -> taking.copy(isPickingTask = !taking.isPickingTask) }
            is TalkIntent.TaskTapped ->
                drawUnstarted { taking -> taking.copy(task = intent.task, lost = null, isPickingTask = false) }
            TalkIntent.RecordTapped -> tapRecord()
            is TalkIntent.RecordAnswered -> answerAsk(intent.isGranted)
            TalkIntent.StopTapped -> running?.let(::end)
            TalkIntent.RecordSettingsTapped -> _effects.trySend(TalkEffect.OpenRecordSettings)
            TalkIntent.CloseTapped -> close()
            TalkIntent.LeaveTapped, TalkIntent.DoneTapped -> _effects.trySend(TalkEffect.Left)
            TalkIntent.StayTapped -> drawTaking { taking -> taking.copy(isAskingToLeave = false) }
            is TalkIntent.PlayTapped -> play(intent.place)
        }
    }

    override fun onCleared() {
        recorder.delete(everyTalkTake)
    }

    private fun show() {
        if (!recorder.isAllowed) return
        drawTaking { taking ->
            val isWaitingForMicrophone: Boolean =
                taking.recorder == Recorder.Denied || taking.recorder == Recorder.Asking
            if (isWaitingForMicrophone) taking.copy(recorder = Recorder.Ready) else taking
        }
    }

    private fun hide() {
        played?.stopIfLatest()
        val cut: RunningTake = running ?: return
        forget(cut)
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) { recorder.dropTake() }
        lose(LostTake.Cut)
    }

    private fun tapRecord() {
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        if (running != null || taking.recorder != Recorder.Ready) return
        if (recorder.isAllowed) return record(taking)
        drawTaking { asked -> asked.copy(recorder = Recorder.Asking) }
        _effects.trySend(TalkEffect.AskToRecord)
    }

    private fun answerAsk(isGranted: Boolean) {
        drawTaking { taking ->
            if (taking.recorder != Recorder.Asking) return@drawTaking taking
            taking.copy(recorder = if (isGranted) Recorder.Ready else Recorder.Denied)
        }
    }

    private fun record(taking: TalkUiState.Taking) {
        val started = RunningTake(TakeName.OfTalk(taking.task, taking.place))
        running = started
        drawTaking { drawn -> drawn.copy(lost = null, isPickingTask = false) }
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            val hasRoom: Boolean = taking.hasKeptTake || recorder.freeBytes() >= LEAST_FREE_BYTES_FOR_TALK
            if (running !== started) return@launch
            if (!hasRoom) return@launch refuse(started, LostTake.NoRoom)
            val longest: Duration = started.name.place.longest
            val isRecording: Boolean = recorder.record(started.name, longest, onEnded = { end(started) })
            if (running !== started) return@launch
            if (!isRecording) return@launch refuse(started, LostTake.MicrophoneBusy)
            countDown(started, longest)
        }
    }

    private fun refuse(refused: RunningTake, reason: LostTake) {
        forget(refused)
        lose(reason)
    }

    private fun countDown(started: RunningTake, longest: Duration) {
        started.counting = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            countDownTake(longest, clock) { left: Duration ->
                drawTaking { taking -> taking.copy(recorder = Recorder.Recording(left)) }
            }
        }
    }

    private fun end(ended: RunningTake) {
        if (running !== ended) return
        forget(ended)
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            when (val end: TakeEnd = recorder.stop()) {
                TakeEnd.Cut -> lose(LostTake.Cut)
                is TakeEnd.Kept -> keep(ended.name, end.length)
            }
        }
    }

    private fun keep(name: TakeName.OfTalk, length: Duration) {
        if (length < shortestTalkTake) {
            recorder.delete(setOf(name))
            return lose(LostTake.TooShort)
        }
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        val kept: List<Duration> = taking.keptLengths + length
        if (name.place == TalkPlace.Last) return finish(name.task, kept)
        _state.value = taking.copy(keptLengths = kept, recorder = Recorder.Ready)
    }

    private fun finish(task: TalkTask, kept: List<Duration>) {
        recorder.delete(setOf(TakeName.OfTalk(task, TalkPlace.Second)))
        talks.add(task, finishedAt = clock.now())
        _state.value = TalkUiState.Ended(
            task = task,
            firstLength = kept.first(),
            lastLength = kept.last(),
            asked = null,
            isSounding = false,
        )
    }

    private fun play(place: TalkPlace) {
        val ended: TalkUiState.Ended = _state.value as? TalkUiState.Ended ?: return
        played?.stopIfLatest()
        if (ended.sounding == place) return
        drawEnded { drawn -> drawn.copy(asked = place) }
        played = recorder.play(TakeName.OfTalk(ended.task, place))
    }

    private fun close() {
        val taking: TalkUiState.Taking? = _state.value as? TalkUiState.Taking
        if (taking == null || !taking.hasKeptTake) {
            _effects.trySend(TalkEffect.Left)
            return
        }
        drawTaking { drawn -> drawn.copy(isAskingToLeave = true) }
    }

    private fun lose(lost: LostTake) {
        drawTaking { taking -> taking.copy(recorder = Recorder.Ready, lost = lost) }
    }

    private fun forget(ended: RunningTake) {
        ended.counting?.cancel()
        running = null
    }

    private fun drawTaking(change: (TalkUiState.Taking) -> TalkUiState.Taking) {
        val taking: TalkUiState.Taking = _state.value as? TalkUiState.Taking ?: return
        _state.value = change(taking)
    }

    private fun drawUnstarted(change: (TalkUiState.Taking) -> TalkUiState.Taking) {
        if (running != null) return
        drawTaking { taking -> if (taking.isBeforeFirstTake) change(taking) else taking }
    }

    private fun drawEnded(change: (TalkUiState.Ended) -> TalkUiState.Ended) {
        val ended: TalkUiState.Ended = _state.value as? TalkUiState.Ended ?: return
        _state.value = change(ended)
    }

    private class RunningTake(val name: TakeName.OfTalk) {

        var counting: Job? = null
    }
}

private fun openingOf(task: TalkTask): TalkUiState.Taking = TalkUiState.Taking(
    task = task,
    keptLengths = emptyList(),
    recorder = Recorder.Ready,
    lost = null,
    isAskingToLeave = false,
    isPickingTask = false,
)
