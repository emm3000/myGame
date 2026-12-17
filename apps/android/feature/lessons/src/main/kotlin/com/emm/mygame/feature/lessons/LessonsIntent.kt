package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId

sealed interface LessonsIntent {

    data object ScreenShown : LessonsIntent

    data object ScreenHidden : LessonsIntent

    data object RetryTapped : LessonsIntent

    data class LessonSelected(val lesson: LessonId) : LessonsIntent

    data class StudyTapped(val lesson: LessonId) : LessonsIntent
}
