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
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.projection.repaintDelay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class ReviewTabViewModel(
    private val learner: LearnerRepository,
    words: LearnerWordsRepository,
    talks: FinishedTalks,
    private val clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<ReviewTabUiState> = MutableStateFlow(ReviewTabUiState.Loading)
    val state: StateFlow<ReviewTabUiState> = _state.asStateFlow()

    private var following: Job? = null

    private var shown: LearnerSnapshot? = null

    private var gap: Duration = Duration.ZERO

    private val toWorkOn: ToWorkOnReads = ToWorkOnReads(words, clock, onAnswer = ::drawShown)

    private val follower: ReadFollower<LearnerSnapshot> = object : ReadFollower<LearnerSnapshot>() {
        override fun now(): Instant = this@ReviewTabViewModel.now()

        override fun draw(held: LearnerSnapshot) {
            shown = held
            drawShown()
        }

        override suspend fun read(): ReadAnswer<LearnerSnapshot> = readLearner()

        override fun nextReadAfter(held: LearnerSnapshot, now: Instant): Instant? = held.nextDueAfter(now)

        override fun repaintIn(held: LearnerSnapshot, now: Instant): Duration =
            repaintDelay(held.nextDueAfter(now)?.let { dueAt: Instant -> dueAt - now })
    }

    init {
        viewModelScope.launch {
            state.first { drawn: ReviewTabUiState -> drawn != ReviewTabUiState.Loading }
            talks.startPeriod(clock.now())
        }
    }

    fun onIntent(intent: ReviewTabIntent) {
        when (intent) {
            ReviewTabIntent.ScreenShown -> show()
            ReviewTabIntent.ScreenHidden -> hide()
            ReviewTabIntent.RetryTapped -> retry()
        }
    }

    private fun show() {
        val last: LearnerSnapshot = shown ?: return readFirst()
        following?.cancel()
        following = viewModelScope.launch { follower.follow(last, firstReadAt = now()) }
    }

    private fun hide() {
        following?.cancel()
        toWorkOn.stop()
    }

    private fun retry() {
        when (val drawn: ReviewTabUiState = _state.value) {
            ReviewTabUiState.Loading -> return
            ReviewTabUiState.Failed -> open()
            is ReviewTabUiState.Content ->
                if (drawn.toWorkOn == ReviewTabUiState.ToWorkOn.Unreachable) readWordsAtOnce()
        }
    }

    private fun open() {
        _state.value = ReviewTabUiState.Loading
        toWorkOn.forget()
        readFirst()
    }

    private fun readWordsAtOnce() {
        toWorkOn.readAtOnceIn(viewModelScope)
        drawShown()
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

    private fun drawShown() {
        val held: LearnerSnapshot = shown ?: return
        held.nextDueAt?.let { dueAt: Instant -> toWorkOn.withdrawIfDueSinceSent(dueAt - gap) }
        _state.value = held.reviewTabAt(now = now(), gap = gap, toWorkOn = toWorkOn.shown)
    }

    private suspend fun readLearner(): ReadAnswer<LearnerSnapshot> {
        toWorkOn.readIn(viewModelScope)
        return when (val answer: LearnerReadResult = learner.read()) {
            is LearnerReadResult.Read -> {
                gap = gapOf(answer.learner.readAt, clock)
                ReadAnswer.Read(answer.learner)
            }
            LearnerReadResult.Unreachable -> ReadAnswer.Unreachable
        }
    }

    private fun now(): Instant = serverNow(clock, gap)
}
