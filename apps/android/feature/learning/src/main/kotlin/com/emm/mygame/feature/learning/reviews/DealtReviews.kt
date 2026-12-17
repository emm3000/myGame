package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId

sealed interface DealtReviews {

    fun dealtFrom(read: DueReviews): DueReviews

    data object AllDue : DealtReviews {

        override fun dealtFrom(read: DueReviews): DueReviews = read
    }

    data class OfLesson(val lesson: LessonId) : DealtReviews {

        override fun dealtFrom(read: DueReviews): DueReviews =
            read.copy(due = read.due.filter { review: DueReview -> review.lesson == lesson })
    }
}
