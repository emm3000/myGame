package com.emm.mygame.feature.school

import com.emm.mygame.core.model.learning.LessonId

internal data class SchoolTaps(val start: SchoolUiState.LessonRequestStatus, val selected: LessonId?) {

    fun keptAfterRead(): SchoolTaps {
        if (start == SchoolUiState.LessonRequestStatus.Waiting) return this
        return copy(start = SchoolUiState.LessonRequestStatus.Idle)
    }

    companion object {
        val none: SchoolTaps = SchoolTaps(SchoolUiState.LessonRequestStatus.Idle, selected = null)
    }
}
