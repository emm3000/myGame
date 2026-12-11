package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.LessonId

interface LearnerRepository {

    suspend fun read(): LearnerReadResult

    suspend fun startLesson(lesson: LessonId): LessonStartResult
}
