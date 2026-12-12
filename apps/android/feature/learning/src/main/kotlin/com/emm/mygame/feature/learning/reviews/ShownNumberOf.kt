package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

internal fun shownNumberOf(learner: LearnerSnapshot?, lesson: LessonId): Int? {
    val index: Int = learner?.lessons.orEmpty().indexOfFirst { held: LearnerSnapshot.Lesson -> held.id == lesson }
    return (index + 1).takeIf { number: Int -> number > 0 }
}
