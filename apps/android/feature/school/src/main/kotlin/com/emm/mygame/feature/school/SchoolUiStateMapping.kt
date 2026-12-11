package com.emm.mygame.feature.school

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Duration
import kotlin.time.Instant

internal fun LearnerSnapshot.contentAt(now: Instant, gap: Duration, taps: SchoolTaps): SchoolUiState.Content =
    SchoolUiState.Content(
        lessons = lessons.mapIndexed { index: Int, lesson: LearnerSnapshot.Lesson -> lesson.cardAt(index) },
        texts = texts.map(::textCardOf),
        start = taps.start,
        isHoldoutNoteShown = hasBandStarted,
        bandLines = bandLines,
        reviews = reviewsLineAt(now, gap),
        selected = taps.selected,
    )

internal fun LearnerSnapshot.nextDueAfter(now: Instant): Instant? = nextDueAt?.takeIf { dueAt: Instant -> dueAt > now }

internal fun LearnerSnapshot.numberOf(lesson: LessonId): Int =
    lessons.indexOfFirst { held: LearnerSnapshot.Lesson -> held.id == lesson } + 1

private fun textCardOf(text: LearnerSnapshot.TextTitle): SchoolUiState.TextCard =
    SchoolUiState.TextCard(text = text.id, title = text.title)

private fun LearnerSnapshot.Lesson.cardAt(index: Int): SchoolUiState.LessonCard = SchoolUiState.LessonCard(
    lesson = id,
    number = index + 1,
    theme = theme,
    wordCount = wordCount,
    path = pathCountsOf(standings),
    isStudied = isStudied,
)

private fun pathCountsOf(standings: List<LearnerSnapshot.WordStanding>): SchoolUiState.PathCounts {
    val past: (LearnerSnapshot.WordStanding) -> Int = { step: LearnerSnapshot.WordStanding ->
        standings.count { standing: LearnerSnapshot.WordStanding -> standing > step }
    }
    return SchoolUiState.PathCounts(
        held = past(LearnerSnapshot.WordStanding.NotStarted),
        read = past(LearnerSnapshot.WordStanding.Recognize),
        reviewed = past(LearnerSnapshot.WordStanding.Recall),
        learned = past(LearnerSnapshot.WordStanding.Hold),
    )
}

private fun LearnerSnapshot.reviewsLineAt(now: Instant, gap: Duration): SchoolUiState.ReviewsLine =
    when (val step: LearnerNextStep = nextStep) {
        is LearnerNextStep.Reviews -> SchoolUiState.ReviewsLine.Due(step.count, step.readFirst.firstOrNull())
        is LearnerNextStep.LessonToStudy, is LearnerNextStep.CaughtUp ->
            SchoolUiState.ReviewsLine.NoneDue(nextReviewAt(now, gap))
    }

private fun LearnerSnapshot.nextReviewAt(now: Instant, gap: Duration): SchoolUiState.NextReview? {
    val dueAt: Instant = nextDueAfter(now) ?: return null
    return SchoolUiState.NextReview(remaining = dueAt - now, at = dueAt - gap)
}
