package com.emm.mygame.core.model.learning.overview

sealed interface LessonStartResult {

    data class Started(val learner: LearnerSnapshot) : LessonStartResult

    data object LessonNotFound : LessonStartResult

    data object LessonAlreadyStudied : LessonStartResult

    data object Unreachable : LessonStartResult
}
