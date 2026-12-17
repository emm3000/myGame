package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.sitting.EndAnswer
import com.emm.mygame.feature.learning.reviews.sitting.Sitting
import com.emm.mygame.feature.learning.reviews.sitting.wayOnAfter
import kotlin.time.Duration
import kotlin.time.Instant

internal data class ReviewServerView(
    val gap: Duration,
    val readFirstOnArrival: List<LessonId>?,
    val reread: DueReviews?,
    val isAnswerInDoubt: Boolean,
    val learner: LearnerSnapshot?,
    val sitting: Sitting,
    val words: EndAnswer<LearnerWords>,
) {

    fun opened(sitting: Sitting): ReviewServerView = copy(sitting = sitting, words = EndAnswer.Awaited)

    fun rated(word: WordId, verdict: ReviewVerdict): ReviewServerView =
        copy(sitting = sitting.answered(word, verdict), words = EndAnswer.Awaited)

    fun dealt(reviews: DueReviews): ReviewServerView = copy(
        readFirstOnArrival = readFirstOnArrival ?: reviews.readFirst,
        isAnswerInDoubt = false,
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
        )

    fun endAt(nextDueAt: Instant, now: Instant, isReviewDue: Boolean): ReviewUiState.NothingDue =
        ReviewUiState.NothingDue(
            dueAt = nextDueAt - gap,
            isReviewDue = isReviewDue,
            sitting = sitting.endAt(now, gap, words),
            wayOn = wayOnAfter(sitting, words),
        )

    companion object {
        val none: ReviewServerView = ReviewServerView(
            gap = Duration.ZERO,
            readFirstOnArrival = null,
            reread = null,
            isAnswerInDoubt = false,
            learner = null,
            sitting = Sitting.none,
            words = EndAnswer.Awaited,
        )
    }
}
