package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.ReviewFormatCounts

fun reviewsStepOf(
    count: Int,
    readFirst: List<LessonId> = emptyList(),
    nextLesson: LessonId? = null,
    formats: ReviewFormatCounts = ReviewFormatCounts(recognition = count, recall = 0, sentence = 0),
): LearnerNextStep.Reviews = LearnerNextStep.Reviews(
    count = count,
    formats = formats,
    readFirst = readFirst,
    nextLesson = nextLesson,
)
