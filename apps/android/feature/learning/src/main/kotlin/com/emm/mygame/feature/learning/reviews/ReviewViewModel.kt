package com.emm.mygame.feature.learning.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.town.gapOf
import com.emm.mygame.core.model.town.serverNow
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.projection.countdownTo
import com.emm.mygame.core.projection.repaintDelay
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class ReviewViewModel(
    private val learning: LearningRepository,
    private val learner: LearnerRepository,
    phoneVoice: PhoneVoice,
    private val clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<ReviewUiState> = MutableStateFlow(ReviewUiState.Loading)

    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    private val _effects: Channel<ReviewEffect> = Channel(Channel.BUFFERED)

    val effects: Flow<ReviewEffect> = _effects.receiveAsFlow()

    private val voice = ReviewVoice(phoneVoice)

    private var reads: ReviewReads = ReviewReads.none

    private var learnerReading: Job? = null

    private var server: ReviewServerView = ReviewServerView.none

    private var walked: Int = 0

    private var isShown: Boolean = true

    init {
        open()
        voice.follow(viewModelScope) { redraw(voice::drawnOn) }
    }

    fun onIntent(intent: ReviewIntent) {
        when (intent) {
            ReviewIntent.ScreenShown -> show()
            ReviewIntent.ScreenHidden -> {
                isShown = false
                reads.cancel()
                voice.stopOwn()
            }
            ReviewIntent.RetryTapped -> retry()
            is ReviewIntent.ChoiceChosen -> edit { card: ReviewUiState.ReviewCard ->
                (card as? ReviewUiState.ReviewCard.Recognition)?.copy(chosen = intent.choice) ?: card
            }
            is ReviewIntent.AnswerChanged -> edit { card: ReviewUiState.ReviewCard ->
                (card as? ReviewUiState.ReviewCard.Recall)?.copy(typed = intent.answer) ?: card
            }
            is ReviewIntent.SupportTapped -> redraw { card: ReviewUiState.ReviewCard ->
                card.withSupportTapped(intent.spanIndex)
            }
            ReviewIntent.ListenTapped -> voice.tapListen(_state.value)
            ReviewIntent.ShowTapped -> redraw(ReviewUiState.ReviewCard::withFrameShown)
            ReviewIntent.HintTapped -> hint()
            ReviewIntent.CheckTapped -> check()
            ReviewIntent.NextTapped -> next()
        }
    }

    private fun show() {
        if (isShown) return
        isShown = true
        when (val shown: ReviewUiState = _state.value) {
            ReviewUiState.Loading -> open()
            is ReviewUiState.NothingDue -> wait(shown.dueAt + server.gap)
            ReviewUiState.Failed,
            ReviewUiState.NoCards,
            is ReviewUiState.LessonReady,
            is ReviewUiState.Reviewing,
            -> Unit
        }
    }

    private fun retry() {
        val isWaiting: Boolean = (_state.value as? ReviewUiState.Reviewing)?.isBusy == true
        if (!isWaiting) open()
    }

    private fun open() {
        reads.cancel()
        voice.stopOwn()
        _state.value = ReviewUiState.Loading
        readLearner()
        val reading: Job = viewModelScope.launch {
            when (val answer: ReviewsReadResult = learning.reviews()) {
                ReviewsReadResult.Unreachable -> _state.value = ReviewUiState.Failed
                is ReviewsReadResult.Read -> present(measured(answer.reviews), isDealtFromStack = false)
            }
        }
        reads = reads.copy(reading = reading)
    }

    private fun wait(nextDueAt: Instant) {
        val rereading: Job = viewModelScope.launch { rereadWhenDue(nextDueAt) }
        reads = reads.copy(rereading = rereading)
    }

    private fun readLearner() {
        learnerReading?.cancel()
        learnerReading = viewModelScope.launch {
            val read: LearnerSnapshot = (learner.read() as? LearnerReadResult.Read)?.learner ?: return@launch
            server = server.copy(learner = read)
            _state.value = _state.value.withLearner(read, server.reviewedLesson)
        }
    }

    private fun present(reviews: DueReviews, isDealtFromStack: Boolean) {
        server = server.dealt(reviews)
        val lessonReady: ReviewUiState.LessonReady? = server.lessonReadyIn(reviews)
        val first: DueReview? = reviews.due.firstOrNull()
        val nextDueAt: Instant? = reviews.nextDueAt
        when {
            lessonReady != null -> _state.value = lessonReady
            first != null -> _state.value = ReviewUiState.Reviewing(
                walked = walked,
                dueCount = reviews.due.size,
                card = reviewCardOf(first, voice.listen),
                step = ReviewUiState.ReviewStep.Answering,
                isDealtFromStack = isDealtFromStack,
            )
            nextDueAt == null -> _state.value = ReviewUiState.NoCards
            else -> wait(nextDueAt)
        }
    }

    private suspend fun rereadWhenDue(nextDueAt: Instant) {
        _state.value = server.endAt(nextDueAt)
        delay(countdownTo(finishesAt = nextDueAt, now = serverNow(clock, server.gap)))
        var answer: ReviewsReadResult = learning.reviews()
        while (answer !is ReviewsReadResult.Read) {
            delay(repaintDelay(null))
            answer = learning.reviews()
        }
        present(measured(answer.reviews), isDealtFromStack = false)
    }

    private fun edit(change: (ReviewUiState.ReviewCard) -> ReviewUiState.ReviewCard) {
        val reviewing: ReviewUiState.Reviewing = answerable() ?: return
        _state.value = reviewing.copy(card = change(reviewing.card))
    }

    private fun hint() {
        val reviewing: ReviewUiState.Reviewing = answerable() ?: return
        val recall: ReviewUiState.ReviewCard.Recall = reviewing.card as? ReviewUiState.ReviewCard.Recall ?: return
        _state.value = reviewing.copy(step = ReviewUiState.ReviewStep.Hinting)
        viewModelScope.launch {
            when (val answer: ReviewHintResult = learning.hint(recall.wordId)) {
                is ReviewHintResult.Hinted -> drawn { current: ReviewUiState.Reviewing ->
                    current.copy(card = current.card.withHint(answer.hint), step = ReviewUiState.ReviewStep.Answering)
                }
                is ReviewHintResult.Refused -> stepTo(ReviewUiState.ReviewStep.Refused(answer.refusal))
                ReviewHintResult.Unreachable -> stepTo(ReviewUiState.ReviewStep.Unreachable)
            }
        }
    }

    private fun check() {
        val reviewing: ReviewUiState.Reviewing = answerable() ?: return
        if (reviewing.step == ReviewUiState.ReviewStep.Unreachable) return open()
        val answer: String = reviewing.card.sentAnswer() ?: return
        voice.stopOwn()
        _state.value = reviewing.copy(step = ReviewUiState.ReviewStep.Checking)
        viewModelScope.launch {
            when (val result: ReviewAnswerResult = learning.answer(reviewing.card.wordId, answer)) {
                is ReviewAnswerResult.Answered -> rated(reviewing.card, result.verdict)
                ReviewAnswerResult.Refused(ReviewRefusal.ReviewNotDue) -> open()
                is ReviewAnswerResult.Refused -> stepTo(ReviewUiState.ReviewStep.Refused(result.refusal))
                ReviewAnswerResult.Unreachable -> stepTo(ReviewUiState.ReviewStep.Unreachable)
            }
        }
    }

    private suspend fun rated(card: ReviewUiState.ReviewCard, verdict: ReviewVerdict) {
        val step: ReviewUiState.ReviewStep = ratedStepOf(card, verdict, server.learner)
        if (verdict == ReviewVerdict.NearMiss) return stepTo(step)
        _effects.send(ReviewEffect.Answered)
        server = server.copy(reviewedLesson = server.dealtLesson)
        readLearner()
        val reread: DueReviews? = (learning.reviews() as? ReviewsReadResult.Read)?.reviews?.let(::measured)
        server = server.copy(reread = reread)
        stepTo(step)
    }

    private fun next() {
        val reviewing: ReviewUiState.Reviewing = _state.value as? ReviewUiState.Reviewing ?: return
        if (!reviewing.isRated) return
        voice.stopOwn()
        walked += 1
        val reviews: DueReviews = server.reread ?: return open()
        server = server.copy(reread = null)
        present(reviews, isDealtFromStack = reviewing.step is ReviewUiState.ReviewStep.Correct)
    }

    private fun answerable(): ReviewUiState.Reviewing? =
        (_state.value as? ReviewUiState.Reviewing)?.takeIf { reviewing: ReviewUiState.Reviewing ->
            !reviewing.isBusy && !reviewing.isRated
        }

    private fun stepTo(step: ReviewUiState.ReviewStep) {
        drawn { current: ReviewUiState.Reviewing -> current.copy(step = step) }
    }

    private fun redraw(change: (ReviewUiState.ReviewCard) -> ReviewUiState.ReviewCard) {
        drawn { current: ReviewUiState.Reviewing -> current.copy(card = change(current.card)) }
    }

    private fun drawn(change: (ReviewUiState.Reviewing) -> ReviewUiState.Reviewing) {
        val current: ReviewUiState.Reviewing = _state.value as? ReviewUiState.Reviewing ?: return
        _state.value = change(current)
    }

    private fun measured(read: DueReviews): DueReviews {
        server = server.copy(gap = gapOf(read.readAt, clock))
        return read
    }
}
