package com.emm.mygame.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.KeepGoingRepository
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.report.ReportRepository
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.voice.FrameVoice
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.Clock

class TodayViewModel(
    learners: LearnerRepository,
    towns: TownRepository,
    reports: ReportRepository,
    frames: KeepGoingRepository,
    voice: PhoneVoice,
    recorder: PhoneRecorder,
    clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<TodayUiState> = MutableStateFlow(TodayUiState.Loading)

    val state: StateFlow<TodayUiState> = _state.asStateFlow()

    private val _effects: Channel<TodayEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<TodayEffect> = _effects.receiveAsFlow()

    private val news: TodayNews = TodayNews(reports, viewModelScope, clock, ::draw)

    private val frameVoice = FrameVoice(
        voice = voice,
        recorder = recorder,
        scope = viewModelScope,
        clock = clock,
        onAskToRecord = { _effects.trySend(TodayEffect.AskToRecord) },
        onChange = ::draw,
    )

    private val keepGoing: TodayFrames = TodayFrames(frames, frameVoice, viewModelScope, ::draw)

    private val learner: TodayLearner = TodayLearner(
        learner = learners,
        scope = viewModelScope,
        clock = clock,
        onChange = ::draw,
        onNextStep = keepGoing::follow,
        onLessonStarted = { lesson: LessonId -> _effects.trySend(TodayEffect.LessonStarted(lesson)) },
    )

    private val town: TodayTown =
        TodayTown(towns, viewModelScope, clock, onChange = ::draw, onReadAgain = news::read)

    init {
        learner.followAnswers()
        town.followAnswers()
        frameVoice.followSounds()
    }

    fun onIntent(intent: TodayIntent) {
        when (intent) {
            TodayIntent.ScreenShown -> show()
            TodayIntent.ScreenHidden -> hide()
            TodayIntent.ScreenLeft -> leave()
            TodayIntent.RetryTapped -> learner.retry()
            is TodayIntent.StudyTapped -> learner.study(intent.lesson)
            is TodayIntent.BuildTapped -> town.build(intent.building)
            TodayIntent.NewsCloseTapped -> news.close()
            is TodayIntent.FrameWordTapped -> keepGoing.tap(intent.at)
            is TodayIntent.SayTapped -> keepGoing.say(intent.sentence)
            is TodayIntent.RecordAnswered -> frameVoice.answerAsk(intent.isGranted)
            is TodayIntent.Voice -> tapVoice(intent)
        }
    }

    private fun tapVoice(intent: TodayIntent.Voice) {
        when (intent) {
            TodayIntent.ListenTapped -> frameVoice.listen()
            TodayIntent.RecordTapped -> frameVoice.record()
            TodayIntent.StopTapped -> frameVoice.stop()
            TodayIntent.PlayTakeTapped -> frameVoice.playTake()
            TodayIntent.RecordSettingsTapped -> _effects.trySend(TodayEffect.OpenRecordSettings)
        }
    }

    private fun show() {
        frameVoice.show()
        keepGoing.expire()
        learner.show()
        town.show()
        news.read()
    }

    private fun hide() {
        learner.hide()
        town.hide()
        frameVoice.hide()
    }

    private fun leave() {
        frameVoice.leave()
        learner.leave()
        town.leave()
    }

    private fun draw() {
        _state.value = learner.contentWith(town.rowsWith(news.whatHappened), keepGoing::offeredOn)
            ?: if (learner.isUnreachable) TodayUiState.Failed else TodayUiState.Loading
    }
}
