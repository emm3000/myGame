package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Duration
import kotlin.time.Instant

internal data class ReviewServerView(
    val gap: Duration,
    val readFirstOnArrival: List<LessonId>?,
    val reread: DueReviews?,
    val dealtLesson: LessonId?,
    val isAnswerInDoubt: Boolean,
    val reviewedLesson: LessonId?,
    val learner: LearnerSnapshot?,
) {

    fun dealt(reviews: DueReviews): ReviewServerView = copy(
        readFirstOnArrival = readFirstOnArrival ?: reviews.readFirst,
        dealtLesson = reviews.due.firstOrNull()?.lesson,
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

    fun endAt(nextDueAt: Instant): ReviewUiState.NothingDue =
        ReviewUiState.NothingDue(dueAt = nextDueAt - gap, path = lessonPathOf(learner, reviewedLesson))

    companion object {
        val none: ReviewServerView = ReviewServerView(
            gap = Duration.ZERO,
            readFirstOnArrival = null,
            reread = null,
            dealtLesson = null,
            isAnswerInDoubt = false,
            reviewedLesson = null,
            learner = null,
        )
    }
}
