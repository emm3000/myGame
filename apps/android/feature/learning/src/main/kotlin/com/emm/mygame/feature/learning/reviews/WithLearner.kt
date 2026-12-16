package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal fun ReviewUiState.withLearner(learner: LearnerSnapshot): ReviewUiState = when (this) {
    is ReviewUiState.LessonReady -> copy(number = shownNumberOf(learner, lesson))
    ReviewUiState.Loading,
    ReviewUiState.Failed,
    ReviewUiState.NoCards,
    is ReviewUiState.NothingDue,
    is ReviewUiState.Reviewing,
    -> this
}
