package com.emm.mygame.feature.lessons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.ReadFollower
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.readUntilReached
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.projection.repaintDelay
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LessonsViewModel(private val learner: LearnerRepository, private val clock: Clock) : ViewModel() {

    private val _state: MutableStateFlow<LessonsUiState> = MutableStateFlow(LessonsUiState.Loading)

    val state: StateFlow<LessonsUiState> = _state.asStateFlow()

    private val _effects: Channel<LessonsEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<LessonsEffect> = _effects.receiveAsFlow()

    private var following: Job? = null

    private var shown: LearnerSnapshot? = null

    private var taps: LessonsTaps = LessonsTaps.none

    private var gap: Duration = Duration.ZERO

    private var isShown: Boolean = true

    private val follower: ReadFollower<LearnerSnapshot> = object : ReadFollower<LearnerSnapshot>() {
        override fun now(): Instant = serverNow(clock, gap)

        override fun draw(held: LearnerSnapshot): Unit = this@LessonsViewModel.draw(held)

        override suspend fun read(): ReadAnswer<LearnerSnapshot> = readLearner()

        override fun nextReadAfter(held: LearnerSnapshot, now: Instant): Instant? = held.nextDueAfter(now)

        override fun repaintIn(held: LearnerSnapshot, now: Instant): Duration =
            repaintDelay(held.nextDueAfter(now)?.let { dueAt: Instant -> dueAt - now })
    }

    init {
        open()
    }

    fun onIntent(intent: LessonsIntent) {
        when (intent) {
            LessonsIntent.ScreenShown -> show()
            LessonsIntent.ScreenHidden -> hide()
            LessonsIntent.ScreenLeft -> taps = taps.copy(areWordsAwaited = false)
            LessonsIntent.RetryTapped -> if (_state.value == LessonsUiState.Failed) open()
            is LessonsIntent.TopicTapped -> move { content -> content.placeOn(intent.topic) }
            is LessonsIntent.NodeTapped -> move { content -> content.place.withTapped(intent.node) }
            LessonsIntent.NowTapped -> move { null }
            is LessonsIntent.StudyTapped -> start(intent.lesson)
        }
    }

    private fun show() {
        if (isShown) return
        isShown = true
        taps = taps.copy(isReturning = true)
        val last: LearnerSnapshot? = shown
        when {
            last != null ->
                following = viewModelScope.launch { follower.follow(last, firstReadAt = serverNow(clock, gap)) }
            _state.value == LessonsUiState.Loading -> open()
            _state.value == LessonsUiState.Failed -> readFirst()
        }
    }

    private fun hide() {
        isShown = false
        following?.cancel()
    }

    private fun open() {
        _state.value = LessonsUiState.Loading
        readFirst()
    }

    private fun readFirst() {
        following?.cancel()
        following = viewModelScope.launch {
            val read: LearnerSnapshot =
                readUntilReached(::readLearner, onUnreachable = { _state.value = LessonsUiState.Failed })
                    ?: return@launch
            follower.follow(read, firstReadAt = read.nextDueAfter(serverNow(clock, gap)))
        }
    }

    private suspend fun readLearner(): ReadAnswer<LearnerSnapshot> =
        when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> {
                taps = taps.keptAfterRead(answer.learner)
                ReadAnswer.Read(measured(answer.learner))
            }
            LearnerReadResult.Unreachable -> ReadAnswer.Unreachable
        }

    private fun move(placeOf: (LessonsUiState.Content) -> LessonsUiState.PathPlace?) {
        val content: LessonsUiState.Content = _state.value as? LessonsUiState.Content ?: return
        taps = taps.copy(place = placeOf(content), isReturning = false)
        shown?.let(::draw)
    }

    private fun start(lesson: LessonId) {
        if (taps.start == LessonsUiState.LessonRequestStatus.Waiting) return
        taps = taps.copy(isReturning = false, areWordsAwaited = true)
        drawStart(LessonsUiState.LessonRequestStatus.Waiting)
        viewModelScope.launch {
            when (val answer: LessonStartResult = learner.startLesson(lesson)) {
                is LessonStartResult.Started -> {
                    restartFrom(answer.learner)
                    if (taps.areWordsAwaited) _effects.send(LessonsEffect.LessonStarted(lesson))
                }
                LessonStartResult.LessonNotFound -> drawRefusal(lesson, LessonsUiState.StartRefusal.LessonNotFound)
                LessonStartResult.LessonAlreadyStudied ->
                    drawRefusal(lesson, LessonsUiState.StartRefusal.LessonAlreadyStudied)
                LessonStartResult.Unreachable -> drawStart(LessonsUiState.LessonRequestStatus.Unreachable(lesson))
            }
        }
    }

    private fun drawRefusal(lesson: LessonId, refusal: LessonsUiState.StartRefusal) {
        drawStart(LessonsUiState.LessonRequestStatus.Refused(lesson, refusal))
    }

    private fun restartFrom(read: LearnerSnapshot) {
        following?.cancel()
        taps = taps.copy(start = LessonsUiState.LessonRequestStatus.Idle, place = null)
        draw(read)
        if (!isShown) return
        following = viewModelScope.launch {
            follower.follow(read, firstReadAt = read.nextDueAfter(serverNow(clock, gap)))
        }
    }

    private fun drawStart(next: LessonsUiState.LessonRequestStatus) {
        taps = taps.copy(start = next)
        _state.update { current: LessonsUiState ->
            if (current is LessonsUiState.Content) current.copy(start = next) else current
        }
    }

    private fun draw(read: LearnerSnapshot) {
        shown = read
        val content: LessonsUiState.Content = read.contentAt(now = serverNow(clock, gap), gap = gap, taps = taps)
        taps = taps.copy(place = content.place)
        _state.value = content
    }

    private fun measured(read: LearnerSnapshot): LearnerSnapshot {
        gap = gapOf(read.readAt, clock)
        return read
    }
}
