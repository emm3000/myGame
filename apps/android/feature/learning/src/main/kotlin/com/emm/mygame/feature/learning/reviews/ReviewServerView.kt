package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.sitting.EndAnswer
import com.emm.mygame.feature.learning.reviews.sitting.Sitting
import com.emm.mygame.feature.learning.reviews.sitting.isTalkOfferedAfter
import com.emm.mygame.feature.learning.reviews.sitting.wayOnAfter
import kotlin.time.Duration
import kotlin.time.Instant

internal data class ReviewServerView(
    val gap: Duration,
    val readFirstOnArrival: List<LessonId>?,
    val reread: DueReviews?,
    val answerInDoubt: WordId?,
    val learner: LearnerSnapshot?,
    val sitting: Sitting,
    val words: EndAnswer<LearnerWords>,
    val learnerAfter: EndAnswer<LearnerSnapshot>,
    val lessonStart: ReviewUiState.LessonStart,
) {

    fun opened(sitting: Sitting): ReviewServerView = copy(sitting = sitting, words = EndAnswer.Awaited)

    fun readingLearner(): ReviewServerView =
        copy(learnerAfter = EndAnswer.Awaited, lessonStart = ReviewUiState.LessonStart.Idle)

    fun learnerRead(answer: LearnerReadResult): ReviewServerView = when (answer) {
        is LearnerReadResult.Read -> copy(
            learner = answer.learner,
            learnerAfter = EndAnswer.Arrived(answer.learner),
            sitting = sitting.openedWith(answer.learner),
        )
        LearnerReadResult.Unreachable -> copy(learnerAfter = EndAnswer.Lost)
    }

    fun wordsRead(answer: EndAnswer<LearnerWords>, now: Instant): ReviewServerView =
        copy(words = answer, sitting = sitting.offeringPracticeAt(now, answer))

    fun rated(word: WordId, verdict: ReviewVerdict): ReviewServerView =
        copy(sitting = sitting.answered(word, verdict), words = EndAnswer.Awaited)

    fun sent(card: ReviewUiState.ReviewCard, result: ReviewAnswerResult): ReviewServerView {
        val isInDoubt: Boolean =
            result == ReviewAnswerResult.Unreachable && card !is ReviewUiState.ReviewCard.Sentence
        return copy(answerInDoubt = card.wordId.takeIf { isInDoubt })
    }

    fun isRereadDueBefore(reviewing: ReviewUiState.Reviewing): Boolean =
        reviewing.card.wordId == answerInDoubt && !reviewing.isBackInDoubt

    fun dealt(reviews: DueReviews): ReviewServerView = copy(
        readFirstOnArrival = readFirstOnArrival ?: reviews.readFirst,
        answerInDoubt = answerInDoubt?.takeIf { word: WordId -> word == reviews.due.firstOrNull()?.wordId },
    )

    fun lessonReadyIn(reviews: DueReviews): ReviewUiState.LessonReady? {
        val lesson: LessonId = reviews.due.firstOrNull()?.lesson ?: return null
        if (lesson !in reviews.readFirst || lesson in readFirstOnArrival.orEmpty()) return null
        return ReviewUiState.LessonReady(lesson = lesson, number = shownNumberOf(learner, lesson))
    }

    fun isLearnerReadDueAfter(verdict: ReviewVerdict): Boolean {
        val hasRetainedLesson: Boolean = (verdict as? ReviewVerdict.Correct)?.retainedLesson != null
        return hasRetainedLesson || reread?.let(::isRoundEndIn) == true
    }

    private fun isRoundEndIn(reviews: DueReviews): Boolean = reviews.due.isEmpty() || lessonReadyIn(reviews) != null

    fun dealing(card: ReviewUiState.ReviewCard, dueCount: Int, isDealtFromStack: Boolean): ReviewUiState.Reviewing =
        ReviewUiState.Reviewing(
            walked = sitting.ratedCount,
            dueCount = dueCount,
            card = card,
            step = ReviewUiState.ReviewStep.Answering,
            isDealtFromStack = isDealtFromStack,
            isBackInDoubt = card.wordId == answerInDoubt,
        )

    fun endAt(nextDueAt: Instant, now: Instant, isReviewDue: Boolean): ReviewUiState.NothingDue =
        ReviewUiState.NothingDue(
            dueAt = nextDueAt - gap,
            isReviewDue = isReviewDue,
            sitting = sitting.endAt(now, gap, words, learnerAfter),
            wayOn = wayOnAfter(sitting, words, learnerAfter, lessonStart, now),
            isTalkOffered = !isReviewDue && isTalkOfferedAfter(sitting, learnerAfter, now),
        )

    fun drawnOn(state: ReviewUiState, now: Instant): ReviewUiState = when (state) {
        is ReviewUiState.LessonReady -> state.copy(number = shownNumberOf(learner, state.lesson))
        is ReviewUiState.NothingDue -> endAt(state.dueAt + gap, now, state.isReviewDue)
        ReviewUiState.Loading,
        ReviewUiState.Failed,
        ReviewUiState.NoCards,
        is ReviewUiState.Reviewing,
        -> state
    }

    companion object {
        val none: ReviewServerView = ReviewServerView(
            gap = Duration.ZERO,
            readFirstOnArrival = null,
            reread = null,
            answerInDoubt = null,
            learner = null,
            sitting = Sitting.openedOn(held = null),
            words = EndAnswer.Awaited,
            learnerAfter = EndAnswer.Awaited,
            lessonStart = ReviewUiState.LessonStart.Idle,
        )
    }
}
