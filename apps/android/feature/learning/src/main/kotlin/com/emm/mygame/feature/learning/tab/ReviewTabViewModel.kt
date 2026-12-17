package com.emm.mygame.feature.learning.tab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.ReadFollower
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.readUntilReached
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.projection.repaintDelay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class ReviewTabViewModel(private val learner: LearnerRepository, private val clock: Clock) : ViewModel() {

    private val _state: MutableStateFlow<ReviewTabUiState> = MutableStateFlow(ReviewTabUiState.Loading)
    val state: StateFlow<ReviewTabUiState> = _state.asStateFlow()

    private var following: Job? = null

    private var shown: LearnerSnapshot? = null

    private var gap: Duration = Duration.ZERO

    private val follower: ReadFollower<LearnerSnapshot> = object : ReadFollower<LearnerSnapshot>() {
        override fun now(): Instant = this@ReviewTabViewModel.now()

        override fun draw(held: LearnerSnapshot) {
            shown = held
            _state.value = held.reviewTabAt(now = now(), gap = gap)
        }

        override suspend fun read(): ReadAnswer<LearnerSnapshot> = readLearner()

        override fun nextReadAfter(held: LearnerSnapshot, now: Instant): Instant? = held.nextDueAfter(now)

        override fun repaintIn(held: LearnerSnapshot, now: Instant): Duration =
            repaintDelay(held.nextDueAfter(now)?.let { dueAt: Instant -> dueAt - now })
    }

    fun onIntent(intent: ReviewTabIntent) {
        when (intent) {
            ReviewTabIntent.ScreenShown -> show()
            ReviewTabIntent.ScreenHidden -> following?.cancel()
            ReviewTabIntent.RetryTapped -> if (_state.value == ReviewTabUiState.Failed) open()
        }
    }

    private fun show() {
        val last: LearnerSnapshot = shown ?: return readFirst()
        following?.cancel()
        following = viewModelScope.launch { follower.follow(last, firstReadAt = now()) }
    }

    private fun open() {
        _state.value = ReviewTabUiState.Loading
        readFirst()
    }

    private fun readFirst() {
        following?.cancel()
        following = viewModelScope.launch {
            val read: LearnerSnapshot =
                readUntilReached(::readLearner, onUnreachable = { _state.value = ReviewTabUiState.Failed })
                    ?: return@launch
            follower.follow(read, firstReadAt = read.nextDueAfter(now()))
        }
    }

    private suspend fun readLearner(): ReadAnswer<LearnerSnapshot> =
        when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> {
                gap = gapOf(answer.learner.readAt, clock)
                ReadAnswer.Read(answer.learner)
            }
            LearnerReadResult.Unreachable -> ReadAnswer.Unreachable
        }

    private fun now(): Instant = serverNow(clock, gap)
}
