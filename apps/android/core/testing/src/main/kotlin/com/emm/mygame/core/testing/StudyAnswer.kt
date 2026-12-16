package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

sealed interface StudyAnswer {

    data class Learner(val learner: LearnerSnapshot, val areCardsFresh: Boolean) : StudyAnswer

    data class Reviews(val reviews: DueReviews) : StudyAnswer

    data object SessionChanged : StudyAnswer
}
