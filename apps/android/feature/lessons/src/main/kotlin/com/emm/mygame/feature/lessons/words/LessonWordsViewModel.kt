package com.emm.mygame.feature.lessons.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.voice.FrameVoice
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class LessonWordsViewModel(
    private val visit: LessonVisit,
    private val learner: LearnerRepository,
    private val readings: LessonReadingRepository,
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

    private var isShown: Boolean = true

    private var gap: Duration? = null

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
        frameVoice.show()
    }

    private fun hide() {
        isShown = false
        frameVoice.hide()
    }

    private fun open() {
        _state.value = LessonWordsUiState.Loading
        viewModelScope.launch {
            val first: LessonWordsUiState = when (visit) {
                is LessonVisit.Study -> firstPartToStudy(visit)
                is LessonVisit.Again -> visit.firstPartOf(readings.readLesson(visit.lesson), frameVoice.state)
            }
            draw(first)
        }
    }

    private suspend fun firstPartToStudy(study: LessonVisit.Study): LessonWordsUiState =
        when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> {
                gap = gapOf(answer.learner.readAt, clock)
                answer.learner.firstPartOf(study.lesson, frameVoice.state)
            }
            LearnerReadResult.Unreachable -> LessonWordsUiState.Failed
        }

    private fun draw(first: LessonWordsUiState) {
        when (first) {
            is LessonWordsUiState.Open -> turnTo(first)
            LessonWordsUiState.Loading,
            LessonWordsUiState.Failed,
            LessonWordsUiState.NothingToRead,
            is LessonWordsUiState.EveryWordKept,
            -> _state.value = first
        }
    }

    private fun showNextWord() {
        val open: LessonWordsUiState.Open = opened() ?: return
        if (!open.isLastWord) turnTo(open.atNextWord())
    }

    private fun openOutLoud() {
        val reading: LessonWordsUiState.Reading = _state.value as? LessonWordsUiState.Reading ?: return
        turnTo(reading.outLoud())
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
        if (sentence.isTooLong) return answerSentence(SentenceFeedbackResult.Refused(OwnSentenceFault.TooLong))
        val word: WordId = shown.word.id
        drawSentence(sentence.copy(check = OwnSentence.Check.Sending))
        viewModelScope.launch {
            val result: SentenceFeedbackResult = feedback.check(word, sentence.text)
            if (outLoud()?.word?.id == word) answerSentence(result)
        }
    }

    private fun answerSentence(result: SentenceFeedbackResult) {
        val sentence: OwnSentence = outLoud()?.ownSentence ?: return
        val answeredAt: Instant? = gap?.let { known: Duration -> serverNow(clock, known) }
        val answered: OwnSentence.Check = OwnSentence.Check.Answered(result, answeredAt = answeredAt)
        drawSentence(sentence.copy(check = answered))
    }

    private fun drawSentence(sentence: OwnSentence) {
        val shown: LessonWordsUiState.OutLoud = outLoud() ?: return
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
