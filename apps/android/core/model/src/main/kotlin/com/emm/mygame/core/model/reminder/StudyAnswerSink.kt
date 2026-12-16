package com.emm.mygame.core.model.reminder

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

interface StudyAnswerSink {

    fun learnerAnswered(learner: LearnerSnapshot, areCardsFresh: Boolean)

    fun reviewsAnswered(reviews: DueReviews)

    fun sessionChanged()
}
