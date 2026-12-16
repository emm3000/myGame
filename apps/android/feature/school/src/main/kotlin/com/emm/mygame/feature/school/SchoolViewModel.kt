package com.emm.mygame.feature.school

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

class SchoolViewModel(private val learner: LearnerRepository, private val clock: Clock) : ViewModel() {

    private val _state: MutableStateFlow<SchoolUiState> = MutableStateFlow(SchoolUiState.Loading)

    val state: StateFlow<SchoolUiState> = _state.asStateFlow()

    private val _effects: Channel<SchoolEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<SchoolEffect> = _effects.receiveAsFlow()

    private var following: Job? = null

    private var shown: LearnerSnapshot? = null

    private var taps: SchoolTaps = SchoolTaps.none

    private var gap: Duration = Duration.ZERO

    private var isShown: Boolean = true

    private val follower: ReadFollower<LearnerSnapshot> = object : ReadFollower<LearnerSnapshot>() {
        override fun now(): Instant = serverNow(clock, gap)

        override fun draw(held: LearnerSnapshot): Unit = this@SchoolViewModel.draw(held)

        override suspend fun read(): ReadAnswer<LearnerSnapshot> {
            val answer: ReadAnswer<LearnerSnapshot> = readLearner()
            if (answer is ReadAnswer.Read) taps = taps.keptAfterRead()
            return answer
        }

        override fun nextReadAfter(held: LearnerSnapshot, now: Instant): Instant? = held.nextDueAfter(now)

        override fun repaintIn(held: LearnerSnapshot, now: Instant): Duration =
            repaintDelay(held.nextDueAfter(now)?.let { dueAt: Instant -> dueAt - now })
    }

    init {
        open()
    }

    fun onIntent(intent: SchoolIntent) {
        when (intent) {
            SchoolIntent.ScreenShown -> show()
            SchoolIntent.ScreenHidden -> hide()
            SchoolIntent.RetryTapped -> if (_state.value == SchoolUiState.Failed) open()
            is SchoolIntent.LessonSelected -> select(intent.lesson)
            is SchoolIntent.StudyTapped -> start(intent.lesson)
        }
    }

    private fun show() {
        if (isShown) return
        isShown = true
        val last: LearnerSnapshot? = shown
        when {
            last != null ->
                following = viewModelScope.launch { follower.follow(last, firstReadAt = serverNow(clock, gap)) }
            _state.value == SchoolUiState.Loading -> open()
            _state.value == SchoolUiState.Failed -> readFirst()
        }
    }

    private fun hide() {
        isShown = false
        following?.cancel()
    }

    private fun open() {
        _state.value = SchoolUiState.Loading
        readFirst()
    }

    private fun readFirst() {
        following?.cancel()
        following = viewModelScope.launch {
            val read: LearnerSnapshot =
                readUntilReached(::readLearner, onUnreachable = { _state.value = SchoolUiState.Failed })
                    ?: return@launch
            follower.follow(read, firstReadAt = read.nextDueAfter(serverNow(clock, gap)))
        }
    }

    private suspend fun readLearner(): ReadAnswer<LearnerSnapshot> =
        when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> ReadAnswer.Read(measured(answer.learner))
            LearnerReadResult.Unreachable -> ReadAnswer.Unreachable
        }

    private fun select(lesson: LessonId) {
        taps = taps.copy(selected = lesson)
        shown?.let(::draw)
    }

    private fun start(lesson: LessonId) {
        if (taps.start == SchoolUiState.LessonRequestStatus.Waiting) return
        drawStart(SchoolUiState.LessonRequestStatus.Waiting)
        viewModelScope.launch {
            when (val answer: LessonStartResult = learner.startLesson(lesson)) {
                is LessonStartResult.Started -> {
                    restartFrom(answer.learner)
                    _effects.send(SchoolEffect.LessonStarted(lesson))
                }
                LessonStartResult.LessonNotFound -> drawRefusal(lesson, SchoolUiState.StartRefusal.LessonNotFound)
                LessonStartResult.LessonAlreadyStudied ->
                    drawRefusal(lesson, SchoolUiState.StartRefusal.LessonAlreadyStudied)
                LessonStartResult.Unreachable -> drawStart(SchoolUiState.LessonRequestStatus.Unreachable(lesson))
            }
        }
    }

    private fun drawRefusal(lesson: LessonId, refusal: SchoolUiState.StartRefusal) {
        drawStart(SchoolUiState.LessonRequestStatus.Refused(lesson, refusal))
    }

    private fun restartFrom(read: LearnerSnapshot) {
        following?.cancel()
        taps = taps.copy(start = SchoolUiState.LessonRequestStatus.Idle)
        draw(read)
        if (!isShown) return
        following = viewModelScope.launch {
            follower.follow(read, firstReadAt = read.nextDueAfter(serverNow(clock, gap)))
        }
    }

    private fun drawStart(next: SchoolUiState.LessonRequestStatus) {
        taps = taps.copy(start = next)
        _state.update { current: SchoolUiState ->
            if (current is SchoolUiState.Content) current.copy(start = next) else current
        }
    }

    private fun draw(read: LearnerSnapshot) {
        shown = read
        _state.value = read.contentAt(now = serverNow(clock, gap), gap = gap, taps = taps)
    }

    private fun measured(read: LearnerSnapshot): LearnerSnapshot {
        gap = gapOf(read.readAt, clock)
        return read
    }
}
