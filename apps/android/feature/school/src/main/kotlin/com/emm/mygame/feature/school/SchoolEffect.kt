package com.emm.mygame.feature.school

import com.emm.mygame.core.model.learning.LessonId

sealed interface SchoolEffect {

    data class LessonStarted(val lesson: LessonId) : SchoolEffect
}
