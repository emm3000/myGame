package com.emm.mygame.feature.learning.reviews

import kotlin.time.Instant

internal fun ReviewUiState.withServer(server: ReviewServerView, now: Instant): ReviewUiState = when (this) {
    is ReviewUiState.LessonReady -> copy(number = shownNumberOf(server.learner, lesson))
    is ReviewUiState.NothingDue -> server.endAt(dueAt + server.gap, now, isReviewDue)
    ReviewUiState.Loading,
    ReviewUiState.Failed,
    ReviewUiState.NoCards,
    is ReviewUiState.Reviewing,
    -> this
}
