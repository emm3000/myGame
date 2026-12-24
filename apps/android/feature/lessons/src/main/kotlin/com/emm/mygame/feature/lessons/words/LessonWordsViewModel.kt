package com.emm.mygame.feature.lessons.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.voice.FrameVoice
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class LessonWordsViewModel(
    private val visit: LessonVisit,
    private val reads: LessonWordsReads,
    private val feedback: SentenceFeedbackRepository,
    voice: PhoneVoice,
    recorder: PhoneRecorder,
    clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<LessonWordsUiState> = MutableStateFlow(LessonWordsUiState.Loading)

    val state: StateFlow<LessonWordsUiState> = _state.asStateFlow()

    private val _effects: Channel<LessonWordsEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<LessonWordsEffect> = _effects.receiveAsFlow()

    private val frameVoice = FrameVoice(
        voice = voice,
        recorder = recorder,
        scope = viewModelScope,
        clock = clock,
        onAskToRecord = { _effects.trySend(LessonWordsEffect.AskToRecord) },
        onChange = ::drawVoice,
    )

    private var isShown: Boolean = true

    private var reading: Job? = null

    private var left: LessonWordsUiState.Open? = null

    init {
        open()
        frameVoice.followSounds()
    }

    fun onIntent(intent: LessonWordsIntent) {
        when (intent) {
            LessonWordsIntent.ScreenShown -> show()
            LessonWordsIntent.ScreenHidden -> hide()
            LessonWordsIntent.RetryTapped -> if (_state.value == LessonWordsUiState.Failed) open()
            LessonWordsIntent.NextWordTapped -> showNextWord()
            LessonWordsIntent.OutLoudTapped -> openOutLoud()
            LessonWordsIntent.SaidTapped -> showSaidSentence()
            is LessonWordsIntent.QuietSwitched -> switchQuiet(intent.isQuiet)
            is LessonWordsIntent.SupportTapped -> tapSupport(intent.support)
            LessonWordsIntent.ListenTapped -> frameVoice.listen()
            LessonWordsIntent.RecordTapped -> frameVoice.record()
            LessonWordsIntent.StopTapped -> frameVoice.stop()
            LessonWordsIntent.PlayTakeTapped -> frameVoice.playTake()
            LessonWordsIntent.RecordSettingsTapped -> _effects.trySend(LessonWordsEffect.OpenRecordSettings)
            is LessonWordsIntent.RecordAnswered -> frameVoice.answerAsk(intent.isGranted)
            LessonWordsIntent.OwnSentenceOpened -> drawSentence(OwnSentence.empty)
            is LessonWordsIntent.OwnSentenceChanged -> writeSentence(intent.text)
            LessonWordsIntent.CheckSentenceTapped -> checkSentence()
        }
    }

    private fun show() {
        if (isShown) return
        isShown = true
        val isReadAgain: Boolean = opened() != null || _state.value == LessonWordsUiState.Loading
        if (visit is LessonVisit.Study || !isReadAgain) return frameVoice.show()
        left = opened() ?: left
        open()
    }

    private fun hide() {
        isShown = false
        frameVoice.hide()
        if (visit !is LessonVisit.Study) reading?.cancel()
    }

    private fun open() {
        _state.value = LessonWordsUiState.Loading
        reading = viewModelScope.launch {
            reads.readsOf(visit, frameVoice::state, hasWordsAhead = { opened()?.hasWordsAhead == true }).collect(::draw)
        }
    }

    private fun draw(read: LessonWordsRead) {
        when (read) {
            is LessonWordsRead.Opened -> drawFirst(read.firstPart)
            is LessonWordsRead.StillShown -> {
                val shown: LessonWordsUiState.Open = opened() ?: return
                _state.value = shown.withAheadIn(read.words)
            }
        }
    }

    private fun drawFirst(part: LessonWordsUiState) {
        if (part !is LessonWordsUiState.Open) {
            _state.value = part
            return
        }
        turnTo(left?.let(part::resumedFrom) ?: part)
        if (isShown) frameVoice.show()
    }

    private fun showNextWord() {
        val open: LessonWordsUiState.Open = opened() ?: return
        if (!open.isLastWord) turnTo(open.atNextWord())
    }

    private fun openOutLoud() {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        if (reading.outLoudWords.isNotEmpty()) return turnTo(reading.outLoud())
        frameVoice.moveTo(null)
        _state.value = LessonWordsUiState.EveryWordKept(number = reading.number, theme = reading.theme)
    }

    private fun showSaidSentence() {
        val shown: LessonWordsUiState.OutLoud = outLoud() ?: return
        turnTo(shown.copy(isSaid = true))
    }

    private fun switchQuiet(isQuiet: Boolean) {
        val shown: LessonWordsUiState.OutLoud = outLoud() ?: return
        turnTo(shown.copy(isQuiet = isQuiet))
    }

    private fun turnTo(next: LessonWordsUiState.Open) {
        frameVoice.moveTo(next.spokenFrame)
        _state.value = next.withVoice(frameVoice.state)
    }

    private fun writeSentence(text: String) {
        if (outLoud()?.ownSentence?.check == OwnSentence.Check.Sending) return
        drawSentence(OwnSentence(text = text, check = OwnSentence.Check.Unasked))
    }

    private fun checkSentence() {
        val shown: LessonWordsUiState.OutLoud = outLoud() ?: return
        val sentence: OwnSentence = shown.ownSentence ?: return
        if (sentence.check == OwnSentence.Check.Sending) return
        val word: WordId = shown.word.id
        if (sentence.isTooLong) return answerSentence(word, SentenceFeedbackResult.Refused(OwnSentenceFault.TooLong))
        drawSentence(sentence.copy(check = OwnSentence.Check.Sending))
        viewModelScope.launch { answerSentence(word, feedback.check(word, sentence.text)) }
    }

    private fun answerSentence(word: WordId, result: SentenceFeedbackResult) {
        val answer = OwnSentence.Check.Answered(result, answeredAt = reads.now())
        val shown: LessonWordsUiState.OutLoud? = outLoud()
        if (shown != null) _state.value = shown.withAnswer(word, answer)
        left = (left as? LessonWordsUiState.OutLoud)?.withAnswer(word, answer) ?: left
    }

    private fun drawSentence(sentence: OwnSentence) {
        val shown: LessonWordsUiState.OutLoud = outLoud() ?: return
        if (!shown.offersOwnSentence) return
        _state.value = shown.copy(ownSentence = sentence)
    }

    private fun tapSupport(support: LessonWordsUiState.ShownSupport) {
        val open: LessonWordsUiState.Open = opened() ?: return
        _state.value = open.withSupport(support.takeIf { tapped -> tapped != open.shownSupport })
    }

    private fun drawVoice() {
        val open: LessonWordsUiState.Open = opened() ?: return
        _state.value = open.withVoice(frameVoice.state)
    }

    private fun opened(): LessonWordsUiState.Open? = _state.value as? LessonWordsUiState.Open

    private fun outLoud(): LessonWordsUiState.OutLoud? = _state.value as? LessonWordsUiState.OutLoud
}
