package com.emm.mygame.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.KeepGoingRepository
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.report.ReportRepository
import com.emm.mygame.core.model.town.HeldTown
import com.emm.mygame.core.model.town.ReadAnswer
import com.emm.mygame.core.model.town.ReadFollower
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.building.TownWorkResult
import com.emm.mygame.core.model.town.school.TownLessonResult
import com.emm.mygame.core.model.town.serverNow
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.projection.repaintDelay
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.voice.FrameVoice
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
import kotlin.time.Instant

class TodayViewModel(
    private val towns: TownRepository,
    private val reports: ReportRepository,
    private val frames: KeepGoingRepository,
    voice: PhoneVoice,
    recorder: PhoneRecorder,
    private val clock: Clock,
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

    private val keepGoing: TodayFrames =
        TodayFrames(frames, frameVoice, viewModelScope, ::draw) { _effects.send(TodayEffect.NoTown) }

    private var held: HeldTown? = null

    private var requests: TodayRequests = TodayRequests()

    private var visit: TodayVisit = TodayVisit()

    private var reading: Job? = null

    private var following: Job? = null

    private val follower: ReadFollower<TownSnapshot> = object : ReadFollower<TownSnapshot>() {
        override fun now(): Instant = this@TodayViewModel.now()

        override fun draw(held: TownSnapshot): Unit = this@TodayViewModel.draw()

        override suspend fun read(): ReadAnswer<TownSnapshot> {
            news.read()
            return when (val answer: TownReadResult = readTown()) {
                is TownReadResult.Read -> ReadAnswer.Read(answer.town)
                TownReadResult.NoTown -> ReadAnswer.Ended
                TownReadResult.Unreachable -> ReadAnswer.Unreachable
            }
        }

        override fun nextReadAfter(held: TownSnapshot, now: Instant): Instant? =
            held.countdownsAt().filter { countdown: Instant -> countdown > now }.minOrNull()

        override fun repaintIn(held: TownSnapshot, now: Instant): Duration =
            held.shownLeftAt(now)?.let(::repaintDelay) ?: Duration.INFINITE
    }

    init {
        viewModelScope.launch { towns.town.collect(::hold) }
        frameVoice.followSounds()
    }

    fun onIntent(intent: TodayIntent) {
        when (intent) {
            TodayIntent.ScreenShown -> show()
            TodayIntent.ScreenHidden -> hide()
            TodayIntent.ScreenLeft -> leave()
            TodayIntent.RetryTapped -> if (_state.value == TodayUiState.Failed) read()
            is TodayIntent.StudyTapped -> study(intent.lesson)
            is TodayIntent.BuildTapped -> build(intent.building)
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
        visit = visit.copy(isShown = true)
        frameVoice.show()
        keepGoing.expire()
        read()
        news.read()
        held?.let { shown: HeldTown -> keepGoing.follow(shown.town.nextStep) }
        follow()
    }

    private fun hide() {
        visit = visit.copy(isShown = false)
        following?.cancel()
        frameVoice.hide()
    }

    private fun leave() {
        visit = visit.copy(away = null)
        frameVoice.leave()
        draw()
    }

    private fun read() {
        if (reading?.isActive == true) return
        if (held == null) _state.value = TodayUiState.Loading
        reading = viewModelScope.launch {
            when (readTown()) {
                is TownReadResult.Read -> Unit
                TownReadResult.NoTown -> _effects.send(TodayEffect.NoTown)
                TownReadResult.Unreachable -> if (held == null) _state.value = TodayUiState.Failed
            }
        }
    }

    private suspend fun readTown(): TownReadResult {
        val answer: TownReadResult = towns.read()
        val away: TownSnapshot.Away = (answer as? TownReadResult.Read)?.town?.away ?: return answer
        visit = visit.copy(away = away)
        draw()
        return answer
    }

    private fun study(lesson: LessonId) {
        if (held == null || requests.lesson == TodayUiState.LessonStart.Starting) return
        requests = requests.copy(lesson = TodayUiState.LessonStart.Starting)
        draw()
        viewModelScope.launch {
            val answered: TodayUiState.LessonStart = when (val answer: TownLessonResult = towns.startLesson(lesson)) {
                is TownLessonResult.Answered -> TodayUiState.LessonStart.Idle
                is TownLessonResult.Refused -> TodayUiState.LessonStart.Refused(answer.refusal)
                TownLessonResult.Unreachable -> TodayUiState.LessonStart.Unreachable
            }
            requests = requests.copy(lesson = answered)
            draw()
        }
    }

    private fun build(building: TownBuildingKind) {
        if (held == null || requests.build is StartStatus.Waiting) return
        requests = requests.copy(build = StartStatus.Waiting(building))
        draw()
        viewModelScope.launch {
            val answered: StartStatus = when (val answer: TownWorkResult = towns.startWork(building)) {
                is TownWorkResult.Answered -> StartStatus.Idle
                is TownWorkResult.Refused -> StartStatus.Refused(building, answer.refusal)
                TownWorkResult.Unreachable -> StartStatus.Unreachable(building)
            }
            requests = requests.copy(build = answered)
            draw()
        }
    }

    private fun hold(next: HeldTown?) {
        held = next
        requests = TodayRequests(
            lesson = if (requests.lesson == TodayUiState.LessonStart.Starting) {
                TodayUiState.LessonStart.Starting
            } else {
                TodayUiState.LessonStart.Idle
            },
            build = requests.build.takeIf { build: StartStatus -> build is StartStatus.Waiting } ?: StartStatus.Idle,
        )
        draw()
        next?.let { shown: HeldTown -> keepGoing.follow(shown.town.nextStep) }
        follow()
    }

    private fun follow() {
        following?.cancel()
        val town: TownSnapshot = held?.town ?: return
        if (!visit.isShown) return
        following = viewModelScope.launch { follower.follow(town, firstReadAt = town.countdownsAt().minOrNull()) }
    }

    private fun TownSnapshot.shownLeftAt(now: Instant): Duration? {
        val countdownsLeft: List<Duration> = countdownsAt()
            .filter { countdown: Instant -> countdown > now }
            .map { countdown: Instant -> countdown - now }
        return (countdownsLeft + listOfNotNull(nearestReadyLeft())).minOrNull()
    }

    private fun nearestReadyLeft(): Duration? = (_state.value as? TodayUiState.Content)?.locked
        ?.mapNotNull { row: TodayUiState.Locked -> (row.block as? BlockReason.Resources)?.ready?.remaining }
        ?.filter { left: Duration -> left > Duration.ZERO }
        ?.minOrNull()

    private fun draw() {
        val shown: HeldTown = held ?: return
        val gained: List<TownSnapshot.Cost> = visit.away?.gained.orEmpty()
        _state.value = shown.town.todayAt(
            now = now(),
            gap = shown.gap,
            requests = requests,
            gained = gained,
            whatHappened = news.whatHappened,
            keepGoing = keepGoing.offeredOn(shown.town.nextStep),
        )
    }

    private fun now(): Instant = serverNow(clock, held?.gap ?: Duration.ZERO)
}
