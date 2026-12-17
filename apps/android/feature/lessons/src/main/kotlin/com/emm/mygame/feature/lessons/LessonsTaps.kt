package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId

internal data class LessonsTaps(val start: LessonsUiState.LessonRequestStatus, val selected: LessonId?) {

    fun keptAfterRead(): LessonsTaps {
        if (start == LessonsUiState.LessonRequestStatus.Waiting) return this
        return copy(start = LessonsUiState.LessonRequestStatus.Idle)
    }

    companion object {
        val none: LessonsTaps = LessonsTaps(LessonsUiState.LessonRequestStatus.Idle, selected = null)
    }
}
