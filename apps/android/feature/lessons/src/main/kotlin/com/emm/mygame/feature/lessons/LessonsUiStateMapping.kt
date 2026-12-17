package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import com.emm.mygame.core.model.learning.overview.pathCountsOf
import kotlin.time.Duration
import kotlin.time.Instant

internal fun LearnerSnapshot.contentAt(now: Instant, gap: Duration, taps: LessonsTaps): LessonsUiState.Content =
    LessonsUiState.Content(
        lessons = lessons.mapIndexed { index: Int, lesson: LearnerSnapshot.Lesson -> lesson.cardAt(index) },
        texts = texts.map(::textCardOf),
        start = taps.start,
        bandLines = bandLines,
        reviews = reviewsLineAt(now, gap),
        selected = taps.selected,
    )

private fun textCardOf(text: LearnerSnapshot.TextTitle): LessonsUiState.TextCard =
    LessonsUiState.TextCard(text = text.id, title = text.title)

private fun LearnerSnapshot.Lesson.cardAt(index: Int): LessonsUiState.LessonCard = LessonsUiState.LessonCard(
    lesson = id,
    number = index + 1,
    theme = theme,
    wordCount = words.size,
    path = pathCountsOf(words.mapNotNull(LearnerSnapshot.Word::standing)),
    isStudied = isStudied,
)

private fun LearnerSnapshot.reviewsLineAt(now: Instant, gap: Duration): LessonsUiState.ReviewsLine =
    when (val step: LearnerNextStep = nextStep) {
        is LearnerNextStep.Reviews -> LessonsUiState.ReviewsLine.Due(step.count, step.readFirst.firstOrNull())
        is LearnerNextStep.LessonToStudy, is LearnerNextStep.CaughtUp ->
            LessonsUiState.ReviewsLine.NoneDue(nextReviewAt(now, gap))
    }

private fun LearnerSnapshot.nextReviewAt(now: Instant, gap: Duration): LessonsUiState.NextReview? {
    val dueAt: Instant = nextDueAfter(now) ?: return null
    return LessonsUiState.NextReview(remaining = dueAt - now, at = dueAt - gap)
}
