package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.LessonId
import kotlinx.coroutines.flow.StateFlow

interface LearnerRepository {

    val learner: StateFlow<LearnerSnapshot?>

    suspend fun read(): LearnerReadResult

    suspend fun startLesson(lesson: LessonId): LessonStartResult
}
