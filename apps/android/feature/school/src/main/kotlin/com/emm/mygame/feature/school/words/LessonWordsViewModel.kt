package com.emm.mygame.feature.school.words

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.town.HeldTown
import com.emm.mygame.core.model.town.ReadAnswer
import com.emm.mygame.core.model.town.ReadFollower
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownReader
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.gapOf
import com.emm.mygame.core.model.town.serverNow
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.projection.repaintDelay
import com.emm.mygame.core.ui.voice.FrameVoice
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class LessonWordsViewModel(
    private val walk: LessonWalk,
    private val towns: TownReader,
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

    private var following: Job? = null

    private var shown: LessonRead? = null

    private var taps: LessonWordsTaps = LessonWordsTaps.none

    private var gap: Duration = Duration.ZERO

    private var isShown: Boolean = true

    private val follower: ReadFollower<LessonRead> = object : ReadFollower<LessonRead>() {
        override val isStoppedWithNoReadAhead: Boolean = true

        override fun now(): Instant = serverNow(clock, gap)

        override fun draw(held: LessonRead): Unit = this@LessonWordsViewModel.draw(held)

        override suspend fun read(): ReadAnswer<LessonRead> = readLesson()

        override fun nextReadAfter(held: LessonRead, now: Instant): Instant? = held.nextFinishAfter(now)

        override fun repaintIn(held: LessonRead, now: Instant): Duration =
            repaintDelay(held.remainingOf(walk.lesson, now))
    }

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
        val last: LessonRead? = shown
        when {
            last != null ->
                following = viewModelScope.launch { follower.follow(last, firstReadAt = serverNow(clock, gap)) }
            _state.value == LessonWordsUiState.Loading -> open()
        }
    }

    private fun hide() {
        isShown = false
        following?.cancel()
        frameVoice.hide()
    }

    private fun open() {
        val held: HeldTown? = towns.town.value?.takeIf(::isDrawnAlone)
        if (held != null) return openHeld(held)
        _state.value = LessonWordsUiState.Loading
        following = viewModelScope.launch {
            when (val answer: ReadAnswer<LessonRead> = readLesson()) {
                is ReadAnswer.Read ->
                    follower.follow(answer.read, answer.read.nextFinishAfter(serverNow(clock, gap)))
                ReadAnswer.Ended -> Unit
                ReadAnswer.Unreachable -> _state.value = LessonWordsUiState.Failed
            }
        }
    }

    private fun isDrawnAlone(held: HeldTown): Boolean =
        LessonRead(held.town, readFirst = null).isDrawableWithoutReadFirst(walk.lesson, serverNow(clock, held.gap))

    private fun openHeld(held: HeldTown) {
        gap = held.gap
        val read: LessonRead = LessonRead(held.town, readFirst = null)
        draw(read)
        following = viewModelScope.launch { follower.follow(read, firstReadAt = serverNow(clock, gap)) }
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
        shown = read
        val drawnWord: TownSnapshot.WordReading? = (_state.value as? LessonWordsUiState.Reading)?.word
        val next: LessonWordsUiState = read.stateOf(walk, taps, frameVoice.state, now = serverNow(clock, gap))
        val nextWord: TownSnapshot.WordReading? = (next as? LessonWordsUiState.Reading)?.word
        if (drawnWord != null && nextWord != null && nextWord != drawnWord) taps = taps.copy(shownSupport = null)
        if (drawnWord != null && nextWord != null && nextWord.id != drawnWord.id) {
            taps = taps.copy(ownSentence = OwnSentence.empty)
        }
        frameVoice.followRead(nextWord?.toSpokenFrame())
        _state.value = if (next is LessonWordsUiState.Reading) {
            next.copy(shownSupport = taps.shownSupport, voice = frameVoice.state, ownSentence = taps.ownSentence)
        } else {
            next
        }
    }

    private suspend fun readLesson(): ReadAnswer<LessonRead> {
        val town: TownSnapshot = when (val answer: TownReadResult = towns.read()) {
            is TownReadResult.Read -> answer.town
            TownReadResult.NoTown -> {
                _effects.send(LessonWordsEffect.NoTown)
                return ReadAnswer.Ended
            }
            TownReadResult.Unreachable -> return ReadAnswer.Unreachable
        }
        gap = gapOf(town.readAt, clock)
        return when (val answer: ReviewsReadResult = learning.reviews()) {
            is ReviewsReadResult.Read -> ReadAnswer.Read(LessonRead(town, answer.reviews.readFirst))
            ReviewsReadResult.Unreachable -> ReadAnswer.Unreachable
        }
    }
}
