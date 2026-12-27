package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.RetainedLesson
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.network.generated.models.ComparedFrameSpan
import com.emm.mygame.core.network.generated.models.ComparedTypedSpan
import com.emm.mygame.core.network.generated.models.CorrectVerdict
import com.emm.mygame.core.network.generated.models.DueReview as WireDueReview
import com.emm.mygame.core.network.generated.models.RecallReview
import com.emm.mygame.core.network.generated.models.RecognitionReview
import com.emm.mygame.core.network.generated.models.RecognitionReviewChoicesInner
import com.emm.mygame.core.network.generated.models.RetainedLesson as WireRetainedLesson
import com.emm.mygame.core.network.generated.models.ReviewVerdict as WireReviewVerdict
import com.emm.mygame.core.network.generated.models.Reviews
import com.emm.mygame.core.network.generated.models.SentenceComparison as WireSentenceComparison
import com.emm.mygame.core.network.generated.models.SentenceReview
import com.emm.mygame.core.network.platform.toKotlinInstant

internal fun Reviews.toDueReviews(): DueReviews = DueReviews(
    due = due.map { review: WireDueReview -> review.toDueReview() },
    readFirst = readFirst.map(::LessonId),
    nextDueAt = nextDueAt?.toKotlinInstant(),
    readAt = readAt.toKotlinInstant(),
)

private fun WireDueReview.toDueReview(): DueReview = when (this) {
    is WireDueReview.RecognitionWrapper -> value.toRecognition()
    is WireDueReview.RecallWrapper -> value.toRecall()
    is WireDueReview.SentenceWrapper -> value.toSentence()
}

private fun RecognitionReview.toRecognition(): DueReview.Recognition = DueReview.Recognition(
    wordId = WordId(wordId),
    lesson = LessonId(lessonId),
    dueAt = dueAt.toKotlinInstant(),
    word = word,
    frame = frame.toFrameSpans(),
    choices = choices.map { choice: RecognitionReviewChoicesInner ->
        ReviewChoice(id = ChoiceId(choice.choiceId), gloss = choice.gloss)
    },
)

private fun RecallReview.toRecall(): DueReview.Recall = DueReview.Recall(
    wordId = WordId(wordId),
    lesson = LessonId(lessonId),
    dueAt = dueAt.toKotlinInstant(),
    gloss = gloss,
    gappedFrame = gappedFrame.toFrameSpans(),
)

private fun SentenceReview.toSentence(): DueReview.Sentence = DueReview.Sentence(
    wordId = WordId(wordId),
    lesson = LessonId(lessonId),
    dueAt = dueAt.toKotlinInstant(),
    gloss = gloss,
    gappedFrame = gappedFrame.toFrameSpans(),
    comparison = comparison?.toSentenceComparison(),
)

private fun WireSentenceComparison.toSentenceComparison(): SentenceComparison =
    sentenceComparisonOf(word = word, frame = frame, typed = typed)

private fun sentenceComparisonOf(
    word: String,
    frame: List<ComparedFrameSpan>,
    typed: List<ComparedTypedSpan>,
): SentenceComparison = SentenceComparison(
    word = word,
    frame = frame.map { span: ComparedFrameSpan ->
        SentenceComparison.FrameSpan(text = span.text, isMissed = span.isMissed)
    },
    typed = typed.map { span: ComparedTypedSpan ->
        SentenceComparison.TypedSpan(text = span.text, isExtra = span.isExtra)
    },
)

internal fun WireReviewVerdict.toReviewVerdict(): ReviewVerdict = when (this) {
    is WireReviewVerdict.NearmissWrapper -> ReviewVerdict.NearMiss
    is WireReviewVerdict.CorrectWrapper -> value.toCorrect()
    is WireReviewVerdict.WrongWrapper -> ReviewVerdict.Wrong(
        word = value.word,
        gloss = value.gloss,
        dueAt = value.dueAt.toKotlinInstant(),
        frame = value.frame,
    )
    is WireReviewVerdict.ComparisonWrapper -> ReviewVerdict.Comparison(
        sentenceComparisonOf(word = value.word, frame = value.frame, typed = value.typed),
    )
    is WireReviewVerdict.CloseWrapper ->
        ReviewVerdict.Close(word = value.word, gloss = value.gloss, dueAt = value.dueAt.toKotlinInstant())
}

private fun CorrectVerdict.toCorrect(): ReviewVerdict.Correct = ReviewVerdict.Correct(
    word = word,
    gloss = gloss,
    dueAt = dueAt.toKotlinInstant(),
    retainedLesson = retainedLesson?.toRetainedLesson(),
    frame = frame,
)

private fun WireRetainedLesson.toRetainedLesson(): RetainedLesson =
    RetainedLesson(lesson = LessonId(lessonId), words = words)
