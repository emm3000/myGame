package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal data class LessonsTaps(
    val start: LessonsUiState.LessonRequestStatus,
    val place: LessonsUiState.PathPlace?,
    val isReturning: Boolean,
    val areWordsAwaited: Boolean,
) {

    fun keptAfterRead(read: LearnerSnapshot): LessonsTaps {
        val isWaiting: Boolean = start == LessonsUiState.LessonRequestStatus.Waiting
        val hasNowMoved: Boolean = place?.openedOn != read.nowOnPath()
        return copy(
            start = if (isWaiting) start else LessonsUiState.LessonRequestStatus.Idle,
            place = if (isReturning && hasNowMoved) null else place,
            isReturning = false,
        )
    }

    companion object {
        val none: LessonsTaps = LessonsTaps(
            start = LessonsUiState.LessonRequestStatus.Idle,
            place = null,
            isReturning = false,
            areWordsAwaited = false,
        )
    }
}
