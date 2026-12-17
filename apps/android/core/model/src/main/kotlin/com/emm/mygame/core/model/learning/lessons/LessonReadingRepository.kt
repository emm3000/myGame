package com.emm.mygame.core.model.learning.lessons

import com.emm.mygame.core.model.learning.LessonId

interface LessonReadingRepository {

    suspend fun readLesson(lesson: LessonId): LessonReadingResult
}
