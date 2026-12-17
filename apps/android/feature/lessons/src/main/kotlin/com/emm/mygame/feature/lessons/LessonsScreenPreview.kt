package com.emm.mygame.feature.lessons

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val previewDone: PathNode.Lesson = PathNode.Lesson(
    lesson = LessonId("lesson-1"),
    number = 1,
    theme = "A day at work",
    step = LessonStep.Done,
    words = listOf("team", "office", "boss"),
    keptWordCount = 2,
    action = LessonAction.StudyAgain,
)

private val previewNow: PathNode.Lesson = previewDone.copy(
    lesson = LessonId("lesson-2"),
    number = 2,
    theme = "Messages to the team",
    step = LessonStep.Now,
    keptWordCount = 0,
    action = LessonAction.Study,
)

private val previewAhead: PathNode.Lesson = previewNow.copy(
    lesson = LessonId("lesson-3"),
    number = 3,
    theme = "A call with a client",
    step = LessonStep.Ahead,
)

private val previewText: PathNode.Text = PathNode.Text(text = TextId("text-1"), title = "A New Course")

private val previewReviews: PathNode.Reviews = PathNode.Reviews(count = 5, readFirst = null)

private val previewContent: LessonsUiState.Content = LessonsUiState.Content(
    paths = listOf(
        TopicPath(LearnerSnapshot.Topic.Work, studiedCount = 0, lessonCount = 0, nodes = emptyList()),
        TopicPath(
            topic = LearnerSnapshot.Topic.DayToDay,
            studiedCount = 1,
            lessonCount = 3,
            nodes = listOf(previewDone, previewText, previewNow, previewAhead),
        ),
    ),
    now = previewNow.id,
    place = LessonsUiState.PathPlace(previewNow.id, LearnerSnapshot.Topic.DayToDay, card = previewNow.id),
    start = LessonsUiState.LessonRequestStatus.Idle,
    caughtUp = null,
)

private val previewReviewsContent: LessonsUiState.Content = previewContent.copy(
    paths = listOf(
        TopicPath(
            topic = LearnerSnapshot.Topic.DayToDay,
            studiedCount = 1,
            lessonCount = 2,
            nodes = listOf(previewDone, previewReviews, previewAhead),
        ),
    ),
    now = previewReviews.id,
    place = LessonsUiState.PathPlace(previewReviews.id, LearnerSnapshot.Topic.DayToDay, card = previewReviews.id),
)

private class LessonsUiStates : PreviewParameterProvider<LessonsUiState> {

    override val values: Sequence<LessonsUiState> = sequenceOf(
        previewContent,
        previewReviewsContent,
        previewContent.copy(
            start = LessonsUiState.LessonRequestStatus.Refused(
                previewNow.lesson,
                LessonsUiState.StartRefusal.LessonAlreadyStudied,
            ),
        ),
        previewContent.copy(place = previewContent.place.copy(topic = LearnerSnapshot.Topic.Work, card = null)),
        previewContent.copy(
            now = null,
            place = previewContent.place.copy(openedOn = null, card = previewDone.id),
            caughtUp = LessonsUiState.CaughtUp(
                nextReview = LessonsUiState.NextReview(3.hours, at = Instant.parse("2026-11-12T18:00:00Z")),
                newestText = previewText,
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
