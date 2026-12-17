package com.emm.mygame.feature.lessons.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.voice.FrameVoice
import kotlin.time.Clock
import kotlin.time.Duration
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class LessonWordsViewModel(
    private val walk: LessonWalk,
    private val learner: LearnerRepository,
    private val learning: LearningRepository,
    private val feedback: SentenceFeedbackRepository,
    voice: PhoneVoice,
    recorder: PhoneRecorder,
    private val clock: Clock,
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

    private var taps: LessonWordsTaps = LessonWordsTaps.none

    private var isShown: Boolean = true

    private var gap: Duration = Duration.ZERO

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
            is LessonWordsIntent.SupportTapped -> tapSupport(intent.support)
            LessonWordsIntent.ListenTapped -> frameVoice.listen()
            LessonWordsIntent.RecordTapped -> frameVoice.record()
            LessonWordsIntent.StopTapped -> frameVoice.stop()
            LessonWordsIntent.PlayTakeTapped -> frameVoice.playTake()
            LessonWordsIntent.RecordSettingsTapped -> _effects.trySend(LessonWordsEffect.OpenRecordSettings)
            is LessonWordsIntent.RecordAnswered -> frameVoice.answerAsk(intent.isGranted)
            is LessonWordsIntent.OwnSentenceChanged -> writeSentence(intent.text)
            LessonWordsIntent.CheckSentenceTapped -> checkSentence()
        }
    }

    private fun show() {
        if (isShown) return
        isShown = true
        frameVoice.show()
    }

    private fun hide() {
        isShown = false
        frameVoice.hide()
    }

    private fun open() {
        _state.value = LessonWordsUiState.Loading
        viewModelScope.launch {
            val read: LessonRead? = readLesson()
            if (read == null) {
                _state.value = LessonWordsUiState.Failed
                return@launch
            }
            draw(read)
        }
    }

    private fun showNextWord() {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        taps = LessonWordsTaps.none.copy(wordIndex = minOf(reading.index + 1, reading.words.lastIndex))
        frameVoice.moveTo(reading.words[taps.wordIndex].toSpokenFrame())
        _state.value = reading.copy(
            index = taps.wordIndex,
            shownSupport = null,
            voice = frameVoice.state,
            ownSentence = taps.ownSentence,
        )
    }

    private fun writeSentence(text: String) {
        if (taps.ownSentence.check == OwnSentence.Check.Sending) return
        drawSentence(OwnSentence(text = text, check = OwnSentence.Check.Unasked))
    }

    private fun checkSentence() {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        val sentence: OwnSentence = taps.ownSentence
        if (sentence.check == OwnSentence.Check.Sending) return
        if (sentence.isTooLong) return answerSentence(SentenceFeedbackResult.Refused(OwnSentenceFault.TooLong))
        val word: WordId = reading.word.id
        drawSentence(sentence.copy(check = OwnSentence.Check.Sending))
        viewModelScope.launch {
            val result: SentenceFeedbackResult = feedback.check(word, sentence.text)
            val shownWord: WordId? = (_state.value as? LessonWordsUiState.Reading)?.word?.id
            if (shownWord == word) answerSentence(result)
        }
    }

    private fun answerSentence(result: SentenceFeedbackResult) {
        val answered: OwnSentence.Check = OwnSentence.Check.Answered(result, answeredAt = serverNow(clock, gap))
        drawSentence(taps.ownSentence.copy(check = answered))
    }

    private fun drawSentence(sentence: OwnSentence) {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        taps = taps.copy(ownSentence = sentence)
        _state.value = reading.copy(ownSentence = sentence)
    }

    private fun tapSupport(support: LessonWordsUiState.ShownSupport) {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        taps = taps.copy(shownSupport = if (taps.shownSupport == support) null else support)
        _state.value = reading.copy(shownSupport = taps.shownSupport)
    }

    private fun drawVoice() {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        _state.value = reading.copy(voice = frameVoice.state)
    }

    private fun draw(read: LessonRead) {
        val next: LessonWordsUiState = read.stateOf(walk, taps, frameVoice.state)
        frameVoice.followRead((next as? LessonWordsUiState.Reading)?.word?.toSpokenFrame())
        _state.value = if (next is LessonWordsUiState.Reading) next.copy(voice = frameVoice.state) else next
    }

    private suspend fun readLesson(): LessonRead? {
        val read: LearnerSnapshot = when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> answer.learner
            LearnerReadResult.Unreachable -> return null
        }
        gap = gapOf(read.readAt, clock)
        return when (val answer: ReviewsReadResult = learning.reviews()) {
            is ReviewsReadResult.Read -> LessonRead(read, answer.reviews.readFirst)
            ReviewsReadResult.Unreachable -> null
        }
    }
}
