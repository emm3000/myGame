package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Duration

internal data class ReviewServerView(
    val gap: Duration,
    val readFirstOnArrival: List<LessonId>?,
    val reread: DueReviews?,
    val dealtLesson: LessonId?,
    val reviewedLesson: LessonId?,
    val learner: LearnerSnapshot?,
) {

    companion object {
        val none: ReviewServerView = ReviewServerView(
            gap = Duration.ZERO,
            readFirstOnArrival = null,
            reread = null,
            dealtLesson = null,
            reviewedLesson = null,
            learner = null,
        )
    }
}
