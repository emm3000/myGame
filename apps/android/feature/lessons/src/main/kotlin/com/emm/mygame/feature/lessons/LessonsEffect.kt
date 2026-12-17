package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId

sealed interface LessonsEffect {

    data class LessonStarted(val lesson: LessonId) : LessonsEffect
}
