package com.emm.mygame

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.testing.FakeLearningRepository
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

internal fun FakeLearningRepository.answerSchoolHad(lesson: LessonId, readAt: Instant) {
    val nextDueAt: Instant = readAt + 1.hours
    val had = ReviewVerdict.Correct(word = "school", gloss = "escuela", dueAt = nextDueAt, retainedLesson = null)
    answerRead(ReviewsReadResult.Read(DueReviews(listOf(schoolRecognition(lesson, readAt)), emptyList(), null, readAt)))
    answerReview(ReviewAnswerResult.Answered(had))
    answerRead(ReviewsReadResult.Read(DueReviews(emptyList(), emptyList(), nextDueAt, readAt)))
}

private fun schoolRecognition(lesson: LessonId, readAt: Instant): DueReview.Recognition = DueReview.Recognition(
    wordId = WordId("lesson-1-1"),
    lesson = lesson,
    dueAt = readAt,
    word = "school",
    frame = listOf(FrameSpan(text = "The kids walk to school.", support = null)),
    choices = listOf(
        ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "dinero"),
        ReviewChoice(id = ChoiceId("4e5f6a7b"), gloss = "escuela"),
    ),
)
