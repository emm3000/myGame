package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal fun ReviewUiState.withLearner(learner: LearnerSnapshot, reviewed: LessonId?): ReviewUiState = when (this) {
    is ReviewUiState.NothingDue -> copy(path = lessonPathOf(learner, reviewed))
    is ReviewUiState.LessonReady -> copy(number = shownNumberOf(learner, lesson))
    ReviewUiState.Loading,
    ReviewUiState.Failed,
    ReviewUiState.NoCards,
    is ReviewUiState.Reviewing,
    -> this
}
