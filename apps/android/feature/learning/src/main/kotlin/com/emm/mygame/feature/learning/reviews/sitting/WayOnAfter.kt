package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.numberOf
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import kotlin.time.Instant

internal fun wayOnAfter(
    sitting: Sitting,
    words: EndAnswer<LearnerWords>,
    learner: EndAnswer<LearnerSnapshot>,
    start: ReviewUiState.LessonStart,
    now: Instant,
): ReviewUiState.EndWayOn {
    val notDue: List<WordId> = sitting.missedNotDueAt(now)
    if (notDue.isNotEmpty() && words == EndAnswer.Awaited) return ReviewUiState.EndWayOn.Reading
    val practiced: List<WordId> = notDue.filter { word: WordId -> shownWordOf(word, words) != null }
    if (practiced.isNotEmpty()) return ReviewUiState.EndWayOn.Practice(practiced)
    return when (learner) {
        EndAnswer.Awaited -> ReviewUiState.EndWayOn.Reading
        EndAnswer.Lost -> ReviewUiState.EndWayOn.Home
        is EndAnswer.Arrived -> nextStepOf(learner.read, start)
    }
}

private fun nextStepOf(learner: LearnerSnapshot, start: ReviewUiState.LessonStart): ReviewUiState.EndWayOn =
    when (val step: LearnerNextStep = learner.nextStep) {
        is LearnerNextStep.Reviews -> reviewsStepOf(step.readFirst.firstOrNull())
        is LearnerNextStep.LessonToStudy ->
            ReviewUiState.EndWayOn.StudyLesson(step.lesson, number = learner.numberOf(step.lesson), start = start)
        is LearnerNextStep.CaughtUp -> ReviewUiState.EndWayOn.Home
    }

private fun reviewsStepOf(readFirst: LessonId?): ReviewUiState.EndWayOn =
    readFirst?.let(ReviewUiState.EndWayOn::GoOn) ?: ReviewUiState.EndWayOn.StartReviews
