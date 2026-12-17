package com.emm.mygame.feature.lessons.text

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.texts.TextRepository
import com.emm.mygame.core.model.learning.texts.TextResult
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.afterTapOn
import com.emm.mygame.core.ui.voice.FrameVoice
import com.emm.mygame.core.ui.voice.OpenSentence
import com.emm.mygame.core.ui.voice.SpokenFrame
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

class LessonsTextViewModel(
    private val text: TextId,
    private val texts: TextRepository,
    voice: PhoneVoice,
    recorder: PhoneRecorder,
    clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<LessonsTextUiState> = MutableStateFlow(LessonsTextUiState.Loading)

    val state: StateFlow<LessonsTextUiState> = _state.asStateFlow()

    private val _effects: Channel<LessonsTextEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<LessonsTextEffect> = _effects.receiveAsFlow()

    private val frameVoice = FrameVoice(
        voice = voice,
        recorder = recorder,
        scope = viewModelScope,
        clock = clock,
        onAskToRecord = { _effects.trySend(LessonsTextEffect.AskToRecord) },
        onChange = ::drawVoice,
    )

    init {
        open()
        frameVoice.followSounds()
    }

    fun onIntent(intent: LessonsTextIntent) {
        when (intent) {
            LessonsTextIntent.ScreenShown -> frameVoice.show()
            LessonsTextIntent.ScreenHidden -> frameVoice.hide()
            LessonsTextIntent.RetryTapped -> if (_state.value == LessonsTextUiState.Failed) open()
            is LessonsTextIntent.WordTapped -> tap(intent.at)
            is LessonsTextIntent.SayTapped -> say(intent.sentence)
            LessonsTextIntent.ListenTapped -> frameVoice.listen()
            LessonsTextIntent.RecordTapped -> frameVoice.record()
            LessonsTextIntent.StopTapped -> frameVoice.stop()
            LessonsTextIntent.PlayTakeTapped -> frameVoice.playTake()
            LessonsTextIntent.RecordSettingsTapped -> _effects.trySend(LessonsTextEffect.OpenRecordSettings)
            is LessonsTextIntent.RecordAnswered -> frameVoice.answerAsk(intent.isGranted)
        }
    }

    private fun open() {
        _state.value = LessonsTextUiState.Loading
        viewModelScope.launch {
            when (val answer: TextResult = texts.readText(text)) {
                is TextResult.Read ->
                    _state.value = LessonsTextUiState.Reading(answer.text, tapped = null, open = null)
                TextResult.NotOpen -> _state.value = LessonsTextUiState.NotOpen
                TextResult.Unreachable -> _state.value = LessonsTextUiState.Failed
            }
        }
    }

    private fun tap(at: ReadingSpan) {
        val reading: LessonsTextUiState.Reading = _state.value as? LessonsTextUiState.Reading ?: return
        _state.value = reading.copy(tapped = reading.tapped.afterTapOn(at))
    }

    private fun say(sentence: String) {
        val isOpen: Boolean = frameVoice.frame?.text == sentence
        frameVoice.moveTo(if (isOpen) null else SpokenFrame(wordBefore = null, text = sentence))
        drawVoice()
    }

    private fun drawVoice() {
        val reading: LessonsTextUiState.Reading = _state.value as? LessonsTextUiState.Reading ?: return
        _state.value = reading.copy(
            open = frameVoice.frame?.let { frame: SpokenFrame -> OpenSentence(frame.text, frameVoice.state) },
        )
    }
}
