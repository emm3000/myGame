package com.emm.mygame.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.ReadFollower
import com.emm.mygame.core.model.learning.reads.failedReadRetry
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.model.town.TownRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class ShellReadsViewModel(
    private val towns: TownRepository,
    private val learner: LearnerRepository,
    private val clock: Clock,
) : ViewModel() {

    private var reading: Job? = null

    private var learnerOpening: Job? = null

    private var following: Job? = null

    private var follow: LearnerFollow = LearnerFollow.None

    private var held: HeldLearner? = learner.learner.value?.let { HeldLearner(it, gap = Duration.ZERO) }

    private val follower: ReadFollower<LearnerSnapshot> = object : ReadFollower<LearnerSnapshot>() {
        override val isStoppedWithNoReadAhead: Boolean = true

        override fun now(): Instant = this@ShellReadsViewModel.now()

        override fun draw(held: LearnerSnapshot): Unit = Unit

        override suspend fun read(): ReadAnswer<LearnerSnapshot> =
            when (val answer: LearnerReadResult = learner.read()) {
                is LearnerReadResult.Read -> ReadAnswer.Read(answer.learner)
                LearnerReadResult.Unreachable -> ReadAnswer.Unreachable
            }

        override fun nextReadAfter(held: LearnerSnapshot, now: Instant): Instant? = held.nextDueAfter(now)

        override fun repaintIn(held: LearnerSnapshot, now: Instant): Duration = Duration.INFINITE
    }

    init {
        viewModelScope.launch { learner.learner.collect(::hold) }
    }

    fun onIntent(intent: ShellReadsIntent) {
        when (intent) {
            is ShellReadsIntent.ScreenShown -> show(intent.follow)
            ShellReadsIntent.ScreenHidden -> show(LearnerFollow.None)
            ShellReadsIntent.TaskAnswered -> readAnew()
        }
    }

    private fun readAnew() {
        reading?.cancel()
        reading = viewModelScope.launch { towns.readSentAfterNow() }
    }

    private fun show(next: LearnerFollow) {
        follow = next
        if (next == LearnerFollow.FromOpen && held == null) readLearnerOnOpen()
        followHeld()
    }

    private fun readLearnerOnOpen() {
        if (learnerOpening?.isActive == true) return
        learnerOpening = viewModelScope.launch { learner.read() }
    }

    private fun hold(next: LearnerSnapshot?) {
        if (next == held?.learner) return
        held = next?.let { HeldLearner(it, gap = gapOf(it.readAt, clock)) }
        followHeld()
    }

    private fun followHeld() {
        following?.cancel()
        val shown: LearnerSnapshot = held?.learner ?: return
        val firstReadAt: Instant? = when (follow) {
            LearnerFollow.None -> return
            LearnerFollow.FromNextDue -> shown.nextDueAfter(now()) ?: shown.nextDueAt?.let { now() + failedReadRetry }
            LearnerFollow.FromOpen -> shown.nextDueAt
        }
        following = viewModelScope.launch { follower.follow(shown, firstReadAt) }
    }

    private fun now(): Instant = serverNow(clock, held?.gap ?: Duration.ZERO)
}

private data class HeldLearner(val learner: LearnerSnapshot, val gap: Duration)
