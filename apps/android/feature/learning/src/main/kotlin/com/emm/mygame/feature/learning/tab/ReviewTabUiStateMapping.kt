package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.ReviewFormatCounts
import com.emm.mygame.core.model.learning.overview.nextDueAfter
import kotlin.time.Duration
import kotlin.time.Instant

private const val MOST_DUE_WITHOUT_FORMATS: Int = 5

internal fun LearnerSnapshot.reviewTabAt(now: Instant, gap: Duration): ReviewTabUiState.Content =
    ReviewTabUiState.Content(reviews = reviewsAt(now, gap), texts = texts.map(::textRowOf))

private fun LearnerSnapshot.reviewsAt(now: Instant, gap: Duration): ReviewTabUiState.Reviews =
    when (val step: LearnerNextStep = nextStep) {
        is LearnerNextStep.Reviews -> dueOf(step)
        is LearnerNextStep.LessonToStudy, is LearnerNextStep.CaughtUp -> noneDueAt(now, gap)
    }

private fun dueOf(step: LearnerNextStep.Reviews): ReviewTabUiState.Reviews.Due = ReviewTabUiState.Reviews.Due(
    count = step.count,
    formats = if (step.count > MOST_DUE_WITHOUT_FORMATS) step.formats.counted() else emptyList(),
    readFirst = step.readFirst.firstOrNull(),
)

private fun ReviewFormatCounts.counted(): List<ReviewTabUiState.FormatCount> = listOf(
    ReviewTabUiState.FormatCount(ReviewTabUiState.Format.Heard, recognition),
    ReviewTabUiState.FormatCount(ReviewTabUiState.Format.Typed, recall),
    ReviewTabUiState.FormatCount(ReviewTabUiState.Format.WholeSentence, sentence),
).filter { counted: ReviewTabUiState.FormatCount -> counted.count > 0 }

private fun LearnerSnapshot.noneDueAt(now: Instant, gap: Duration): ReviewTabUiState.Reviews {
    if (nextDueAt == null) return ReviewTabUiState.Reviews.NoWords
    val next: ReviewTabUiState.NextReview? = nextDueAfter(now)?.let { dueAt: Instant ->
        ReviewTabUiState.NextReview(remaining = dueAt - now, at = dueAt - gap)
    }
    return ReviewTabUiState.Reviews.NoneDue(next)
}

private fun textRowOf(text: LearnerSnapshot.TextTitle): ReviewTabUiState.TextRow =
    ReviewTabUiState.TextRow(text = text.id, title = text.title)
