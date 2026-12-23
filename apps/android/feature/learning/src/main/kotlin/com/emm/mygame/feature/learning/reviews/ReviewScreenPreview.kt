package com.emm.mygame.feature.learning.reviews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.words.LearnedWord
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val previewListen: ReviewUiState.ListenState = ReviewUiState.ListenState(canListen = true, isSounding = false)

private val previewRecognition: ReviewUiState.ReviewCard.Recognition = ReviewUiState.ReviewCard.Recognition(
    wordId = WordId("lesson-1-2"),
    word = "school",
    frame = listOf(
        FrameSpan(text = "The ", support = null),
        FrameSpan(text = "kids", support = previewSupport(WordSupport.Shown.Beside, "niños")),
        FrameSpan(text = " ", support = null),
        FrameSpan(text = "walk", support = previewSupport(WordSupport.Shown.OnTap, "caminar")),
        FrameSpan(text = " to school.", support = null),
    ),
    choices = listOf(
        ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "dinero"),
        ReviewChoice(id = ChoiceId("4e5f6a7b"), gloss = "escuela"),
        ReviewChoice(id = ChoiceId("8c9d0e1f"), gloss = "granja"),
    ),
    chosen = null,
    openSpan = null,
    isShown = true,
    listen = previewListen,
)

private val previewRecall: ReviewUiState.ReviewCard.Recall = ReviewUiState.ReviewCard.Recall(
    wordId = WordId("lesson-1-1"),
    gloss = "casa",
    gappedFrame = listOf(
        FrameSpan(text = "She ", support = null),
        FrameSpan(text = "goes", support = previewSupport(WordSupport.Shown.OnTap, "ir")),
        FrameSpan(text = " ___ at six.", support = null),
    ),
    typed = "h",
    hint = ReviewHint(words = listOf(ReviewHintWord(firstLetter = "h", letterCount = 4))),
    openSpan = 1,
)

private val previewSentence: ReviewUiState.ReviewCard.Sentence = ReviewUiState.ReviewCard.Sentence(
    wordId = WordId("lesson-1-1"),
    gloss = "casa",
    gappedFrame = listOf(FrameSpan(text = "When do you go ____?", support = null)),
    typed = "When you go to home?",
    hint = null,
    openSpan = null,
    stage = ReviewUiState.SentenceStage.Reading,
    listen = previewListen,
)

private val previewCompared: ReviewUiState.ReviewCard.Sentence = previewSentence.copy(
    stage = ReviewUiState.SentenceStage.Compared(
        SentenceComparison(
            word = "home",
            frame = listOf(
                SentenceComparison.FrameSpan(text = "When ", isMissed = false),
                SentenceComparison.FrameSpan(text = "do", isMissed = true),
                SentenceComparison.FrameSpan(text = " you go home?", isMissed = false),
            ),
            typed = listOf(
                SentenceComparison.TypedSpan(text = "When you go ", isExtra = false),
                SentenceComparison.TypedSpan(text = "to", isExtra = true),
                SentenceComparison.TypedSpan(text = " home?", isExtra = false),
            ),
        ),
    ),
)

private val previewUnitRecall: ReviewUiState.ReviewCard.Recall = ReviewUiState.ReviewCard.Recall(
    wordId = WordId("lesson-units-1"),
    gloss = "rendirse",
    gappedFrame = listOf(FrameSpan(text = "She will not ____ ____.", support = null)),
    typed = "g",
    hint = ReviewHint(
        words = listOf(
            ReviewHintWord(firstLetter = "g", letterCount = 4),
            ReviewHintWord(firstLetter = "u", letterCount = 2),
        ),
    ),
    openSpan = null,
)

private val previewWithheldRecognition: ReviewUiState.ReviewCard.Recognition = previewRecognition.copy(
    word = "this",
    frame = listOf(
        FrameSpan(text = "Things like this ", support = null),
        FrameSpan(text = "go", support = previewDefinition("to move from one place to another")),
        FrameSpan(text = " on in many ", support = null),
        FrameSpan(text = "towns", support = previewDefinition("a place where people live")),
        FrameSpan(text = ".", support = null),
    ),
    openSpan = 1,
)

private fun previewSupport(shown: WordSupport.Shown, text: String): WordSupport =
    WordSupport(shown = shown, text = text, language = WordSupport.Language.Spanish)

private fun previewDefinition(text: String): WordSupport =
    WordSupport(shown = WordSupport.Shown.OnTap, text = text, language = WordSupport.Language.English)

private val previewReviewing: ReviewUiState.Reviewing = ReviewUiState.Reviewing(
    walked = 1,
    dueCount = 4,
    card = previewRecognition,
    step = ReviewUiState.ReviewStep.Answering,
    isDealtFromStack = false,
)

private val previewShownSchool: ReviewUiState.ShownWord = ReviewUiState.ShownWord(
    meaning = LearnerWords.Meaning("escuela", WordSupport.Language.Spanish),
    sentence = listOf(
        KeepGoingSpan(span = FrameSpan(text = "The kids walk to ", support = null), isReadWord = false),
        KeepGoingSpan(span = FrameSpan(text = "school", support = null), isReadWord = true),
        KeepGoingSpan(span = FrameSpan(text = ".", support = null), isReadWord = false),
    ),
)

private val previewSitting: ReviewUiState.SittingEnd = ReviewUiState.SittingEnd(
    firstTryCount = 2,
    answeredCount = 4,
    missed = listOf(
        ReviewUiState.MissedWord(
            id = WordId("lesson-1-2"),
            word = "school",
            gloss = "escuela",
            shown = previewShownSchool,
            remaining = 10.minutes,
            dueAt = Instant.parse("2026-11-05T13:00:00Z"),
        ),
        ReviewUiState.MissedWord(
            id = WordId("lesson-units-2"),
            word = null,
            gloss = "ese tipo de cosas",
            shown = null,
            remaining = -2.minutes,
            dueAt = Instant.parse("2026-11-05T12:48:00Z"),
        ),
    ),
    learned = listOf(
        LearnedWord(word = "school", sentence = previewShownSchool.sentence),
        LearnedWord(word = "work out", sentence = null),
    ),
)

private val previewNavigation: ReviewNavigation = ReviewNavigation(
    onPracticeOpen = {},
    onLessonOpen = {},
    onReviewsOpen = {},
    onHomeOpen = {},
    onClose = {},
)

private val previewEnd: ReviewUiState.NothingDue = ReviewUiState.NothingDue(
    dueAt = Instant.parse("2026-11-05T13:00:00Z"),
    isReviewDue = false,
    sitting = previewSitting,
    wayOn = ReviewUiState.EndWayOn.Practice(listOf(WordId("lesson-1-2"))),
)

private val previewStudy: ReviewUiState.EndWayOn.StudyLesson = ReviewUiState.EndWayOn.StudyLesson(
    lesson = LessonId("lesson-12"),
    number = 12,
    start = ReviewUiState.LessonStart.Idle,
)

private class ReviewUiStates : PreviewParameterProvider<ReviewUiState> {

    override val values: Sequence<ReviewUiState> = sequenceOf(
        previewReviewing.copy(card = previewRecognition.copy(isShown = false)),
        previewReviewing.copy(card = previewRecognition.copy(listen = previewListen.copy(canListen = false))),
        previewReviewing,
        previewReviewing.copy(card = previewRecognition.copy(openSpan = 3)),
        previewReviewing.copy(card = previewWithheldRecognition),
        previewReviewing.copy(card = previewRecall),
        previewReviewing.copy(card = previewUnitRecall),
        previewReviewing.copy(card = previewSentence),
        previewReviewing.copy(card = previewSentence.copy(stage = ReviewUiState.SentenceStage.Writing)),
        previewReviewing.copy(card = previewCompared),
        previewReviewing.copy(card = previewCompared.copy(listen = previewListen.copy(isSounding = true))),
        previewReviewing.copy(card = previewCompared.copy(listen = previewListen.copy(canListen = false))),
        previewReviewing.copy(card = previewCompared, step = ReviewUiState.ReviewStep.Close),
        previewReviewing.copy(card = previewCompared, step = ReviewUiState.ReviewStep.Wrong(correct = "home")),
        previewReviewing.copy(
            card = previewRecognition.copy(chosen = ChoiceId("4e5f6a7b")),
            step = ReviewUiState.ReviewStep.Correct(
                retainedLesson = ReviewUiState.RetainedLesson(number = 1, words = listOf("school", "home")),
            ),
        ),
        previewReviewing.copy(
            card = previewRecall.copy(typed = "house", hint = null),
            step = ReviewUiState.ReviewStep.Wrong(correct = "home"),
        ),
        previewReviewing.copy(step = ReviewUiState.ReviewStep.Unreachable),
        previewEnd.copy(sitting = null),
        previewEnd.copy(sitting = previewSitting.copy(firstTryCount = 4, missed = emptyList())),
        previewEnd,
        previewEnd.copy(isReviewDue = true),
        previewEnd.copy(wayOn = previewStudy),
        previewEnd.copy(wayOn = previewStudy, isReviewDue = true),
        previewEnd.copy(wayOn = previewStudy.copy(start = ReviewUiState.LessonStart.Unreachable)),
        previewEnd.copy(wayOn = ReviewUiState.EndWayOn.StartReviews),
        previewEnd.copy(wayOn = ReviewUiState.EndWayOn.Home, isReviewDue = true),
        previewEnd.copy(wayOn = ReviewUiState.EndWayOn.Reading),
        ReviewUiState.LessonReady(lesson = LessonId("lesson-2"), number = 2),
        ReviewUiState.NoCards,
        ReviewUiState.Loading,
        ReviewUiState.Failed,
    )
}

@PreviewMyGame
@Composable
private fun ReviewScreenPreview(@PreviewParameter(ReviewUiStates::class) state: ReviewUiState) {
    MyGamePreviewSurface {
        ReviewScreen(state = state, onIntent = {}, navigation = previewNavigation)
    }
}

@PreviewMyGame
@Composable
private fun ReviewScreenBothPhasePreview(@PreviewParameter(ReviewUiStates::class) state: ReviewUiState) {
    ProvideCopyLanguage(language = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)) {
        MyGamePreviewSurface {
            ReviewScreen(state = state, onIntent = {}, navigation = previewNavigation)
        }
    }
}
