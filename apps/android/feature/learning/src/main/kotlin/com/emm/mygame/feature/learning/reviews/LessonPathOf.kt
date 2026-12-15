package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.overview.pathCountsOf

internal fun lessonPathOf(learner: LearnerSnapshot?, reviewed: LessonId?): ReviewUiState.LessonPath? {
    if (learner == null) return null
    val index: Int = learner.lessons.indexOfFirst { lesson: LearnerSnapshot.Lesson ->
        if (reviewed == null) lesson.isInProgress() else lesson.id == reviewed
    }
    val lesson: LearnerSnapshot.Lesson = learner.lessons.getOrNull(index) ?: return null
    return ReviewUiState.LessonPath(number = index + 1, counts = pathCountsOf(lesson.standings))
}

private fun LearnerSnapshot.Lesson.isInProgress(): Boolean =
    !isRetained && standings.any { standing: WordStanding -> standing != WordStanding.NotStarted }
