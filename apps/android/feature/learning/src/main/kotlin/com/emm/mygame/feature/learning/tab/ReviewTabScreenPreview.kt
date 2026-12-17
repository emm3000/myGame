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

private val previewNavigation: ReviewTabNavigation =
    ReviewTabNavigation(onReviewsOpen = {}, onLessonOpen = {}, onTextOpen = {}, onHomeOpen = {})

private class ReviewTabStates : PreviewParameterProvider<ReviewTabUiState> {
    override val values: Sequence<ReviewTabUiState> = sequenceOf(
        ReviewTabUiState.Loading,
        ReviewTabUiState.Failed,
        ReviewTabUiState.Content(
            reviews = ReviewTabUiState.Reviews.Due(count = 24, formats = previewFormats, readFirst = null),
            texts = previewTexts,
        ),
        ReviewTabUiState.Content(
            reviews = ReviewTabUiState.Reviews.NoneDue(
                nextReview = ReviewTabUiState.NextReview(remaining = 7.hours, at = previewAt),
            ),
            texts = previewTexts,
        ),
        ReviewTabUiState.Content(reviews = ReviewTabUiState.Reviews.NoWords, texts = emptyList()),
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
