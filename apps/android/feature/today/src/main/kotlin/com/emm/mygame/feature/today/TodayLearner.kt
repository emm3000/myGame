package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import com.emm.mygame.core.model.town.ReadAnswer
import com.emm.mygame.core.model.town.ReadFollower
import com.emm.mygame.core.model.town.gapOf
import com.emm.mygame.core.model.town.serverNow
import com.emm.mygame.core.projection.repaintDelay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class TodayLearner(
    private val learner: LearnerRepository,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val onChange: () -> Unit,
    private val onNextStep: (LearnerNextStep) -> Unit,
) {

    var isUnreachable: Boolean = false
        private set

    private var held: LearnerSnapshot? = learner.learner.value

    private var gap: Duration = Duration.ZERO

    private var start: TodayUiState.LessonStart = TodayUiState.LessonStart.Idle

    private var isShown: Boolean = false

    private var following: Job? = null

    private val follower: ReadFollower<LearnerSnapshot> = object : ReadFollower<LearnerSnapshot>() {
        override fun now(): Instant = this@TodayLearner.now()

        override fun draw(held: LearnerSnapshot): Unit = onChange()

        override suspend fun read(): ReadAnswer<LearnerSnapshot> =
            when (val answer: LearnerReadResult = learner.read()) {
                is LearnerReadResult.Read -> ReadAnswer.Read(answer.learner)
                LearnerReadResult.Unreachable -> ReadAnswer.Unreachable
            }

        override fun nextReadAfter(held: LearnerSnapshot, now: Instant): Instant? = held.nextDueAfter(now)

        override fun repaintIn(held: LearnerSnapshot, now: Instant): Duration =
            held.nextDueAfter(now)?.let { dueAt: Instant -> repaintDelay(dueAt - now) } ?: Duration.INFINITE
    }

    fun followAnswers() {
        scope.launch { learner.learner.filterNotNull().collect(::hold) }
    }

    fun show() {
        isShown = true
        val shown: LearnerSnapshot = held ?: return readFirst()
        onNextStep(shown.nextStep)
        follow(shown, firstReadAt = now())
    }

    fun hide() {
        isShown = false
        following?.cancel()
    }

    fun retry() {
        if (isUnreachable) readFirst()
    }

    fun study(lesson: LessonId) {
        if (start == TodayUiState.LessonStart.Starting) return
        start = TodayUiState.LessonStart.Starting
        onChange()
        scope.launch {
            start = when (learner.startLesson(lesson)) {
                is LessonStartResult.Started -> TodayUiState.LessonStart.Idle
                LessonStartResult.LessonNotFound -> TodayUiState.LessonStart.LessonNotFound
                LessonStartResult.LessonAlreadyStudied -> TodayUiState.LessonStart.LessonAlreadyStudied
                LessonStartResult.Unreachable -> TodayUiState.LessonStart.Unreachable
            }
            onChange()
        }
    }

    fun contentWith(
        town: TodayUiState.TownRows?,
        keepGoingOn: (LearnerNextStep) -> TodayUiState.KeepGoing?,
    ): TodayUiState.Content? = held?.let { shown: LearnerSnapshot ->
        shown.todayAt(now(), gap, start, town, keepGoing = keepGoingOn(shown.nextStep))
    }

    private fun readFirst() {
        isUnreachable = false
        onChange()
        following?.cancel()
        following = scope.launch {
            if (learner.read() != LearnerReadResult.Unreachable) return@launch
            isUnreachable = true
            onChange()
        }
    }

    private fun hold(next: LearnerSnapshot) {
        if (next != held) gap = gapOf(next.readAt, clock)
        held = next
        isUnreachable = false
        if (start != TodayUiState.LessonStart.Starting) start = TodayUiState.LessonStart.Idle
        onChange()
        onNextStep(next.nextStep)
        if (isShown) follow(next, firstReadAt = next.nextDueAfter(now()))
    }

    private fun follow(shown: LearnerSnapshot, firstReadAt: Instant?) {
        following?.cancel()
        following = scope.launch { follower.follow(shown, firstReadAt) }
    }

    private fun now(): Instant = serverNow(clock, gap)
}
