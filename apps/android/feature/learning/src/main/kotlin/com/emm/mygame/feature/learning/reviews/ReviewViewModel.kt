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
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.gapOf
import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.projection.countdownTo
import com.emm.mygame.feature.learning.reviews.sentence.turnedTo
import com.emm.mygame.feature.learning.reviews.sitting.EndClock
import com.emm.mygame.feature.learning.reviews.sitting.EndReads
import com.emm.mygame.feature.learning.reviews.sitting.Sitting
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReviewViewModel(
    private val dealt: DealtReviews,
    private val learning: LearningRepository,
    learner: LearnerRepository,
    words: LearnerWordsRepository,
    phoneVoice: PhoneVoice,
    private val clock: Clock,
    zone: () -> ZoneId,
) : ViewModel() {

    private val _state: MutableStateFlow<ReviewUiState> = MutableStateFlow(ReviewUiState.Loading)

    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    private val voice = ReviewVoice(phoneVoice)

    private val endReads = EndReads(learner, words, viewModelScope, EndClock(clock, zone) { server.gap }, ::follow)

    val effects: Flow<ReviewEffect> = endReads.effects

    private val ended: ReviewUiState.NothingDue?
        get() = _state.value as? ReviewUiState.NothingDue

    private var reads: ReviewReads = ReviewReads.none

    private var server: ReviewServerView = ReviewServerView.none

    private var isShown: Boolean = true

    init {
        open(sitting = endReads.newSitting())
        voice.follow(viewModelScope) { redraw(voice::drawnOn) }
    }

    fun onIntent(intent: ReviewIntent) {
        when (intent) {
            ReviewIntent.ScreenShown -> show()
            ReviewIntent.ScreenHidden -> {
                isShown = false
                reads.cancel()
                endReads.stopWords()
                voice.stopOwn()
            }
            ReviewIntent.RetryTapped -> if ((_state.value as? ReviewUiState.Reviewing)?.isBusy != true) open()
            ReviewIntent.StartTapped -> if (ended?.canStartReviews == true) open(sitting = endReads.newSitting())
            ReviewIntent.StudyTapped -> ended?.lessonToStart?.let(endReads::startLesson)
            is ReviewIntent.ChoiceChosen -> edit { it.withChosen(intent.choice) }
            is ReviewIntent.AnswerChanged -> drawn { it.withTyped(intent.answer) }
            is ReviewIntent.SupportTapped -> redraw { it.withSupportTapped(intent.spanIndex) }
            ReviewIntent.ListenTapped -> voice.tapListen(_state.value)
            ReviewIntent.ShowTapped -> redraw(voice::shownOn)
            ReviewIntent.WriteTapped -> edit { it.turnedTo(ReviewUiState.SentenceStage.Writing) }
            ReviewIntent.ReadAgainTapped -> edit { it.turnedTo(ReviewUiState.SentenceStage.Reading) }
            is ReviewIntent.GradeTapped -> grade(intent.grade)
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
            is ReviewUiState.NothingDue -> wait(shown.dueAt + server.gap, shown.isReviewDue)
            ReviewUiState.Failed,
            ReviewUiState.NoCards,
            is ReviewUiState.LessonReady,
            is ReviewUiState.Reviewing,
            -> Unit
        }
    }

    private fun open(sitting: Sitting = server.sitting) {
        server = server.opened(sitting)
        reads.cancel()
        endReads.stopWords()
        voice.stopOwn()
        _state.value = ReviewUiState.Loading
        endReads.readLearner()
        val reading: Job = viewModelScope.launch {
            when (val answer: ReviewsReadResult = learning.reviews()) {
                ReviewsReadResult.Unreachable -> _state.value = ReviewUiState.Failed
                is ReviewsReadResult.Read -> present(measured(answer.reviews), isDealtFromStack = false)
            }
        }
        reads = reads.copy(reading = reading)
    }

    private fun wait(nextDueAt: Instant, isReviewDue: Boolean) {
        voice.leaveCard()
        val rereading: Job = viewModelScope.launch { rereadWhenDue(nextDueAt, isReviewDue) }
        reads = reads.copy(rereading = rereading)
        endReads.readWordsAfter(server.sitting)
    }

    private fun follow(change: (ReviewServerView) -> ReviewServerView) {
        server = change(server)
        _state.value = server.drawnOn(_state.value, serverNow(clock, server.gap))
    }

    private fun present(reviews: DueReviews, isDealtFromStack: Boolean) {
        server = server.dealt(reviews)
        val lessonReady: ReviewUiState.LessonReady? = server.lessonReadyIn(reviews)
        val first: DueReview? = reviews.due.firstOrNull()
        val nextDueAt: Instant? = reviews.nextDueAt
        when {
            lessonReady != null -> _state.value = lessonReady
            first != null -> _state.value = server.dealing(
                card = voice.dealtOn(reviewCardOf(first, voice.listen)),
                dueCount = reviews.due.size,
                isDealtFromStack = isDealtFromStack,
            )
            nextDueAt == null -> _state.value = ReviewUiState.NoCards
            else -> wait(nextDueAt, isReviewDue = false)
        }
    }

    private suspend fun rereadWhenDue(nextDueAt: Instant, isReviewDue: Boolean) {
        val now: Instant = serverNow(clock, server.gap)
        _state.value = server.endAt(nextDueAt, now, isReviewDue)
        delay(countdownTo(finishesAt = nextDueAt, now = now))
        val reread: DueReviews = measured(learning.reviewsOnceReached())
        if (reread.due.isEmpty()) return present(reread, isDealtFromStack = false)
        if (ended == null) return
        _state.value = server.endAt(nextDueAt, serverNow(clock, server.gap), isReviewDue = true)
    }

    private fun edit(change: (ReviewUiState.Reviewing) -> ReviewUiState.Reviewing) {
        val reviewing: ReviewUiState.Reviewing = answerable() ?: return
        _state.value = change(reviewing)
    }

    private fun hint() {
        val reviewing: ReviewUiState.Reviewing = answerable() ?: return
        if (!reviewing.card.isHintable) return
        _state.value = reviewing.copy(step = ReviewUiState.ReviewStep.Hinting)
        viewModelScope.launch {
            val answer: ReviewHintResult = learning.hint(reviewing.card.wordId)
            drawn { it.withHintAnswer(answer) }
        }
    }

    private fun check() {
        val card: ReviewUiState.ReviewCard = answerable()?.card ?: return
        if (server.isAnswerInDoubt && card !is ReviewUiState.ReviewCard.Sentence) return open()
        val answer: String = card.sentAnswer() ?: return
        send(card) { learning.answer(card.wordId, answer) }
    }

    private fun grade(grade: SentenceGrade) {
        val card: ReviewUiState.ReviewCard = answerable()?.card ?: return
        send(card) { learning.grade(card.wordId, grade) }
    }

    private fun send(card: ReviewUiState.ReviewCard, request: suspend () -> ReviewAnswerResult) {
        voice.stopOwn()
        stepTo(ReviewUiState.ReviewStep.Checking)
        viewModelScope.launch {
            val result: ReviewAnswerResult = request()
            server = server.copy(isAnswerInDoubt = result == ReviewAnswerResult.Unreachable)
            when (result) {
                is ReviewAnswerResult.Answered -> rated(card, result.verdict)
                ReviewAnswerResult.Refused(ReviewRefusal.ReviewNotDue) -> open()
                is ReviewAnswerResult.Refused -> stepTo(ReviewUiState.ReviewStep.Refused(result.refusal))
                ReviewAnswerResult.Unreachable -> stepTo(ReviewUiState.ReviewStep.Unreachable)
            }
        }
    }

    private suspend fun rated(card: ReviewUiState.ReviewCard, verdict: ReviewVerdict) {
        val step: ReviewUiState.ReviewStep = ratedStepOf(card, verdict, server.learner)
        if (verdict is ReviewVerdict.Comparison) {
            return drawn { it.turnedTo(ReviewUiState.SentenceStage.Compared(verdict.comparison)) }
        }
        if (verdict == ReviewVerdict.NearMiss) return stepTo(step)
        server = server.rated(card.wordId, verdict)
        val reread: DueReviews? = (learning.reviews() as? ReviewsReadResult.Read)?.reviews?.let(::measured)
        server = server.copy(reread = reread)
        if (server.isLearnerReadDueAfter(verdict)) endReads.readLearner()
        stepTo(step)
    }

    private fun next() {
        val reviewing: ReviewUiState.Reviewing = _state.value as? ReviewUiState.Reviewing ?: return
        if (!reviewing.isRated) return
        voice.leaveCard()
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
        return dealt.dealtFrom(read)
    }
}
