package com.emm.mygame.feature.school.text

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.town.TownTextRepository
import com.emm.mygame.core.model.town.TownTextResult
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

class SchoolTextViewModel(
    private val text: TextId,
    private val texts: TownTextRepository,
    voice: PhoneVoice,
    recorder: PhoneRecorder,
    clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<SchoolTextUiState> = MutableStateFlow(SchoolTextUiState.Loading)

    val state: StateFlow<SchoolTextUiState> = _state.asStateFlow()

    private val _effects: Channel<SchoolTextEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<SchoolTextEffect> = _effects.receiveAsFlow()

    private val frameVoice = FrameVoice(
        voice = voice,
        recorder = recorder,
        scope = viewModelScope,
        clock = clock,
        onAskToRecord = { _effects.trySend(SchoolTextEffect.AskToRecord) },
        onChange = ::drawVoice,
    )

    init {
        open()
        frameVoice.followSounds()
    }

    fun onIntent(intent: SchoolTextIntent) {
        when (intent) {
            SchoolTextIntent.ScreenShown -> frameVoice.show()
            SchoolTextIntent.ScreenHidden -> frameVoice.hide()
            SchoolTextIntent.RetryTapped -> if (_state.value == SchoolTextUiState.Failed) open()
            is SchoolTextIntent.WordTapped -> tap(intent.at)
            is SchoolTextIntent.SayTapped -> say(intent.sentence)
            SchoolTextIntent.ListenTapped -> frameVoice.listen()
            SchoolTextIntent.RecordTapped -> frameVoice.record()
            SchoolTextIntent.StopTapped -> frameVoice.stop()
            SchoolTextIntent.PlayTakeTapped -> frameVoice.playTake()
            SchoolTextIntent.RecordSettingsTapped -> _effects.trySend(SchoolTextEffect.OpenRecordSettings)
            is SchoolTextIntent.RecordAnswered -> frameVoice.answerAsk(intent.isGranted)
        }
    }

    private fun open() {
        _state.value = SchoolTextUiState.Loading
        viewModelScope.launch {
            when (val answer: TownTextResult = texts.readText(text)) {
                is TownTextResult.Read ->
                    _state.value = SchoolTextUiState.Reading(answer.text, tapped = null, open = null)
                TownTextResult.NotOpen -> _state.value = SchoolTextUiState.NotOpen
                TownTextResult.NoTown -> _effects.send(SchoolTextEffect.NoTown)
                TownTextResult.Unreachable -> _state.value = SchoolTextUiState.Failed
            }
        }
    }

    private fun tap(at: ReadingSpan) {
        val reading: SchoolTextUiState.Reading = _state.value as? SchoolTextUiState.Reading ?: return
        _state.value = reading.copy(tapped = reading.tapped.afterTapOn(at))
    }

    private fun say(sentence: String) {
        val isOpen: Boolean = frameVoice.frame?.text == sentence
        frameVoice.moveTo(if (isOpen) null else SpokenFrame(wordBefore = null, text = sentence))
        drawVoice()
    }

    private fun drawVoice() {
        val reading: SchoolTextUiState.Reading = _state.value as? SchoolTextUiState.Reading ?: return
        _state.value = reading.copy(
            open = frameVoice.frame?.let { frame: SpokenFrame -> OpenSentence(frame.text, frameVoice.state) },
        )
    }
}
