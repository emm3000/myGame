package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.LessonId

sealed interface LearnerNextStep {

    data class Reviews(
        val count: Int,
        val formats: ReviewFormatCounts,
        val readFirst: List<LessonId>,
        val nextLesson: LessonId?,
    ) : LearnerNextStep

    data class LessonToStudy(val lesson: LessonId, val text: LearnerSnapshot.TextTitle?) : LearnerNextStep

    data class CaughtUp(val text: LearnerSnapshot.TextTitle?) : LearnerNextStep
}
