package com.emm.mygame.feature.learning.tab

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val previewAt: Instant = Instant.parse("2026-12-18T09:20:00Z")

private val previewTexts: List<ReviewTabUiState.TextRow> = listOf(
    ReviewTabUiState.TextRow(TextId("text-72"), "A Bug Before the Deadline"),
    ReviewTabUiState.TextRow(TextId("text-31"), "A New Course"),
)

private val previewFormats: List<ReviewTabUiState.FormatCount> = listOf(
    ReviewTabUiState.FormatCount(ReviewTabUiState.Format.Heard, count = 3),
    ReviewTabUiState.FormatCount(ReviewTabUiState.Format.Typed, count = 13),
    ReviewTabUiState.FormatCount(ReviewTabUiState.Format.WholeSentence, count = 8),
)

private val previewToWorkOn: ReviewTabUiState.ToWorkOn.Listed = ReviewTabUiState.ToWorkOn.Listed(
    words = listOf(
        ReviewTabUiState.MissedWord("deadline", missedCount = 4, reviewCount = 6),
        ReviewTabUiState.MissedWord("work out", missedCount = 3, reviewCount = 5),
        ReviewTabUiState.MissedWord("reason", missedCount = 3, reviewCount = 6),
    ),
    keptCount = 2,
)

private val previewNavigation: ReviewTabNavigation =
    ReviewTabNavigation(
        onReviewsOpen = {},
        onTalkOpen = {},
        onPracticeOpen = {},
        onLessonOpen = {},
        onTextOpen = {},
        onHomeOpen = {},
    )

private class ReviewTabStates : PreviewParameterProvider<ReviewTabUiState> {
    override val values: Sequence<ReviewTabUiState> = sequenceOf(
        ReviewTabUiState.Loading,
        ReviewTabUiState.Failed,
        ReviewTabUiState.Content(
            reviews = ReviewTabUiState.Reviews.Due(count = 24, formats = previewFormats, readFirst = null),
            toWorkOn = previewToWorkOn,
            texts = previewTexts,
        ),
        ReviewTabUiState.Content(
            reviews = ReviewTabUiState.Reviews.NoneDue(
                nextReview = ReviewTabUiState.NextReview(remaining = 7.hours, at = previewAt),
            ),
            toWorkOn = previewToWorkOn.copy(words = emptyList()),
            texts = previewTexts,
        ),
        ReviewTabUiState.Content(
            reviews = ReviewTabUiState.Reviews.Due(count = 24, formats = previewFormats, readFirst = null),
            toWorkOn = ReviewTabUiState.ToWorkOn.Unreachable,
            texts = previewTexts,
        ),
        ReviewTabUiState.Content(reviews = ReviewTabUiState.Reviews.NoWords, toWorkOn = null, texts = emptyList()),
    )
}

@PreviewMyGame
@Composable
private fun ReviewTabScreenPreview(@PreviewParameter(ReviewTabStates::class) state: ReviewTabUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)) {
        MyGamePreviewSurface {
            ReviewTabScreen(state = state, onIntent = {}, navigation = previewNavigation)
        }
    }
}
