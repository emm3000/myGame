package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.PathCounts
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val previewFirstLesson: LessonId = LessonId("lesson-1")

private val previewOpenLesson: LessonsUiState.LessonCard = LessonsUiState.LessonCard(
    lesson = previewFirstLesson,
    number = 1,
    theme = "A day at work",
    wordCount = 5,
    path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
    isStudied = false,
)

private val previewNextLesson: LessonsUiState.LessonCard = previewOpenLesson.copy(
    lesson = LessonId("lesson-2"),
    number = 2,
    theme = "Messages to the team",
)

private val previewStudiedLesson: LessonsUiState.LessonCard = previewOpenLesson.copy(
    lesson = LessonId("lesson-0"),
    path = PathCounts(held = 5, read = 5, reviewed = 2, learned = 0),
    isStudied = true,
)

private val previewContent: LessonsUiState.Content = LessonsUiState.Content(
    lessons = listOf(previewStudiedLesson, previewOpenLesson, previewNextLesson),
    texts = listOf(LessonsUiState.TextCard(text = TextId("text-1"), title = "A New Course")),
    start = LessonsUiState.LessonRequestStatus.Idle,
    bandLines = listOf(LearnerSnapshot.BandLine(PlacementBand.First, count = 12, total = 875)),
    reviews = LessonsUiState.ReviewsLine.Due(count = 3, readFirst = null),
)

private class LessonsUiStates : PreviewParameterProvider<LessonsUiState> {

    override val values: Sequence<LessonsUiState> = sequenceOf(
        previewContent,
        previewContent.copy(
            start = LessonsUiState.LessonRequestStatus.Refused(
                previewFirstLesson,
                LessonsUiState.StartRefusal.LessonAlreadyStudied,
            ),
        ),
        previewContent.copy(start = LessonsUiState.LessonRequestStatus.Unreachable(previewFirstLesson)),
        previewContent.copy(
            lessons = listOf(previewStudiedLesson),
            reviews = LessonsUiState.ReviewsLine.NoneDue(
                LessonsUiState.NextReview(remaining = 3.hours, at = Instant.parse("2026-11-12T18:00:00Z")),
            ),
        ),
        LessonsUiState.Loading,
        LessonsUiState.Failed,
    )
}

@PreviewMyGame
@Composable
private fun LessonsScreenPreview(@PreviewParameter(LessonsUiStates::class) state: LessonsUiState) {
    MyGamePreviewSurface {
        LessonsScreen(state = state, onIntent = {}, onLessonOpen = {}, onTextOpen = {}, onReviewsOpen = {})
    }
}

@PreviewMyGame
@Composable
private fun LessonsScreenLanguagePreview(@PreviewParameter(LessonsLanguages::class) language: CopyLanguage) {
    ProvideCopyLanguage(language = language) {
        MyGamePreviewSurface {
            LessonsScreen(state = previewContent, onIntent = {}, onLessonOpen = {}, onTextOpen = {}, onReviewsOpen = {})
        }
    }
}
