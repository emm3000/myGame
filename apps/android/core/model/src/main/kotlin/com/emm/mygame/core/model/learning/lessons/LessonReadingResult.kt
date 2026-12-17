package com.emm.mygame.core.model.learning.lessons

sealed interface LessonReadingResult {

    data class Read(val reading: LessonReading) : LessonReadingResult

    data object LessonNotFound : LessonReadingResult

    data object Unreachable : LessonReadingResult
}
