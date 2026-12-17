package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

internal val hadHome: ReviewVerdict = ReviewVerdict.Correct(
    word = "home",
    gloss = "casa",
    dueAt = firstReadAt + 10.minutes,
    retainedLesson = null,
)

internal val closeHome: ReviewVerdict =
    ReviewVerdict.Close(word = "home", gloss = "casa", dueAt = firstReadAt + 10.minutes)

internal val missedCoffee: ReviewVerdict =
    ReviewVerdict.Wrong(word = "coffee", gloss = "café", dueAt = firstReadAt + 1.minutes)

internal val hadCoffee: ReviewVerdict = ReviewVerdict.Correct(
    word = "coffee",
    gloss = "café",
    dueAt = firstReadAt + 12.minutes,
    retainedLesson = null,
)

internal val missedHome: ReviewVerdict =
    ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt + 1.minutes)

internal val sentHome: LearnerWords.Word =
    sentWordOf(homeRecall, word = "home", meaning = "casa", sentence = "She goes home at six.")

internal val sentCoffee: LearnerWords.Word =
    sentWordOf(coffeeRecall, word = "coffee", meaning = "café", sentence = "He drinks coffee at nine.")

internal fun sentWordOf(review: DueReview, word: String, meaning: String, sentence: String): LearnerWords.Word =
    LearnerWords.Word(
        id = review.wordId,
        standing = null,
        word = word,
        meaning = LearnerWords.Meaning(meaning, WordSupport.Language.Spanish),
        sentence = sentenceOf(sentence, readWord = word),
    )

internal fun sentenceOf(text: String, readWord: String): List<KeepGoingSpan> {
    val (before: String, after: String) = text.split(readWord, limit = 2)
    return listOf(before to false, readWord to true, after to false).map { (piece: String, isReadWord: Boolean) ->
        KeepGoingSpan(span = FrameSpan(text = piece, support = null), isReadWord = isReadWord)
    }
}

internal fun wordsSent(vararg words: LearnerWords.Word): LearnerWordsResult = LearnerWordsResult.Read(
    LearnerWords(
        words = words.toList(),
        toWorkOn = emptyList(),
        toWorkOnKeptCount = 0,
        learnedLast = emptyList(),
        keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0),
    ),
)

internal fun endWithNoneMissed(wordCount: Int): ReviewUiState.SittingEnd = ReviewUiState.SittingEnd(
    firstTryCount = wordCount,
    answeredCount = wordCount,
    missed = emptyList(),
    learned = emptyList(),
)

internal fun ReviewViewModel.end(): ReviewUiState.NothingDue = state.value as ReviewUiState.NothingDue

internal fun ReviewViewModel.missedWords(): List<ReviewUiState.MissedWord> = end().sitting?.missed.orEmpty()

internal fun TestScope.answer(
    learning: FakeLearningRepository,
    viewModel: ReviewViewModel,
    verdict: ReviewVerdict,
    reread: ReviewsReadResult,
) {
    learning.answerReview(ReviewAnswerResult.Answered(verdict))
    learning.answerRead(reread)
    runCurrent()
    viewModel.onIntent(ReviewIntent.AnswerChanged("typed"))
    viewModel.onIntent(ReviewIntent.CheckTapped)
    runCurrent()
    viewModel.onIntent(ReviewIntent.NextTapped)
    runCurrent()
}
