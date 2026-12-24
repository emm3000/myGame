package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.words.LearnedWord
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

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

private val previewEnd: ReviewUiState.NothingDue = ReviewUiState.NothingDue(
    dueAt = Instant.parse("2026-11-05T13:00:00Z"),
    isReviewDue = false,
    sitting = previewSitting,
    wayOn = ReviewUiState.EndWayOn.Practice(listOf(WordId("lesson-1-2"))),
    isTalkOffered = false,
)

private val previewStudy: ReviewUiState.EndWayOn.StudyLesson = ReviewUiState.EndWayOn.StudyLesson(
    lesson = LessonId("lesson-12"),
    number = 12,
    start = ReviewUiState.LessonStart.Idle,
)

private val previewNoneMissed: ReviewUiState.NothingDue =
    previewEnd.copy(sitting = previewSitting.copy(firstTryCount = 4, missed = emptyList()))

internal val previewEnds: List<ReviewUiState.NothingDue> = listOf(
    previewEnd.copy(sitting = null),
    previewNoneMissed,
    previewNoneMissed.copy(wayOn = previewStudy, isTalkOffered = true),
    previewNoneMissed.copy(wayOn = ReviewUiState.EndWayOn.Home, isTalkOffered = true),
    previewEnd,
    previewEnd.copy(isReviewDue = true),
    previewEnd.copy(wayOn = previewStudy),
    previewEnd.copy(wayOn = previewStudy, isReviewDue = true),
    previewEnd.copy(wayOn = previewStudy.copy(start = ReviewUiState.LessonStart.Unreachable)),
    previewEnd.copy(wayOn = ReviewUiState.EndWayOn.StartReviews),
    previewEnd.copy(wayOn = ReviewUiState.EndWayOn.Home, isReviewDue = true),
    previewEnd.copy(wayOn = ReviewUiState.EndWayOn.Reading),
)
