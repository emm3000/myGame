package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.sentence.TYPED_SENTENCE
import com.emm.mygame.feature.learning.reviews.sentence.homeComparison
import com.emm.mygame.feature.learning.reviews.sentence.homeSentence
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReviewAnswerInDoubtViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    @Test
    fun `sends the word typed in a recall once after its hint is cut`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        askForAHint(viewModel, ReviewHintResult.Unreachable)

        viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()

        assertSentAndNeverReread("home")
    }

    @Test
    fun `sends the second try of a recall after a near-miss and a cut hint`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "hmoe", nearMiss)
        askForAHint(viewModel, ReviewHintResult.Unreachable)

        answer(viewModel, "home", cutAnswer)

        assertSentAndNeverReread("hmoe", "home")
    }

    @Test
    fun `rereads instead of resending a cut answer after a hint that arrives`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "home", cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Hinted(homeHint))

        check(viewModel)

        assertRereadAfterSending("home")
    }

    @Test
    fun `rereads instead of resending a cut answer after a hint that is cut`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "home", cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Unreachable)

        check(viewModel)

        assertRereadAfterSending("home")
    }

    @Test
    fun `rereads instead of resending a cut answer after a hint that is refused`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "home", cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Refused(ReviewRefusal.ReviewNotDue))

        check(viewModel)

        assertRereadAfterSending("home")
    }

    @Test
    fun `rereads instead of sending the word typed over a cut answer`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "hoem", cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Hinted(homeHint))
        viewModel.onIntent(ReviewIntent.AnswerChanged("home"))

        check(viewModel)

        assertRereadAfterSending("hoem")
    }

    @Test
    fun `rereads instead of resending an answer cut after a cut hint`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        askForAHint(viewModel, ReviewHintResult.Unreachable)
        answer(viewModel, "home", cutAnswer)

        check(viewModel)

        assertRereadAfterSending("home")
    }

    @Test
    fun `rereads instead of resending a second try cut after a near-miss and hinted since`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "hmoe", nearMiss)
        answer(viewModel, "home", cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Hinted(homeHint))

        check(viewModel)

        assertRereadAfterSending("hmoe", "home")
    }

    @Test
    fun `sends the word typed on the review read again after a cut answer`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall)
        answer(viewModel, "home", cutAnswer)
        check(viewModel)
        learning.answerRead(dueNow(homeRecall))
        runCurrent()

        answer(viewModel, "home", cutAnswer)

        assertRereadAfterSending("home", "home")
    }

    @Test
    fun `sends the sentence written after its hint is cut`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeSentence)
        askForAHint(viewModel, ReviewHintResult.Unreachable)

        answer(viewModel, TYPED_SENTENCE, cutAnswer)

        assertSentAndNeverReread(TYPED_SENTENCE)
    }

    @Test
    fun `sends a cut sentence again after a hint that arrives`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeSentence)
        answer(viewModel, TYPED_SENTENCE, cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Hinted(homeHint))

        check(viewModel)

        assertSentAndNeverReread(TYPED_SENTENCE, TYPED_SENTENCE)
    }

    @Test
    fun `sends a cut sentence again after a hint that is cut`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeSentence)
        answer(viewModel, TYPED_SENTENCE, cutAnswer)
        askForAHint(viewModel, ReviewHintResult.Unreachable)

        check(viewModel)

        assertSentAndNeverReread(TYPED_SENTENCE, TYPED_SENTENCE)
    }

    @Test
    fun `sends a cut grade again`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeSentence.copy(comparison = homeComparison))
        learning.answerReview(cutAnswer)
        viewModel.onIntent(ReviewIntent.GradeTapped(SentenceGrade.Close))
        runCurrent()

        viewModel.onIntent(ReviewIntent.GradeTapped(SentenceGrade.Close))
        runCurrent()

        assertEquals(
            listOf(SentenceGrade.Close, SentenceGrade.Close),
            learning.grades.map(FakeLearningRepository.GradeRequest::grade),
        )
        assertEquals(1, learning.readCount)
    }

    private fun TestScope.openOn(due: DueReview): ReviewViewModel {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(due))
        runCurrent()
        viewModel.onIntent(ReviewIntent.WriteTapped)
        return viewModel
    }

    private fun TestScope.askForAHint(viewModel: ReviewViewModel, answer: ReviewHintResult) {
        learning.answerHint(answer)
        viewModel.onIntent(ReviewIntent.HintTapped)
        runCurrent()
    }

    private fun TestScope.answer(viewModel: ReviewViewModel, typed: String, result: ReviewAnswerResult) {
        learning.answerReview(result)
        viewModel.onIntent(ReviewIntent.AnswerChanged(typed))
        check(viewModel)
    }

    private fun TestScope.check(viewModel: ReviewViewModel) {
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()
    }

    private fun assertSentAndNeverReread(vararg answers: String) {
        assertEquals(answers.toList(), learning.answers.map(FakeLearningRepository.AnswerRequest::answer))
        assertEquals(1, learning.readCount)
    }

    private fun assertRereadAfterSending(vararg answers: String) {
        assertEquals(answers.toList(), learning.answers.map(FakeLearningRepository.AnswerRequest::answer))
        assertEquals(2, learning.readCount)
    }

    private val cutAnswer: ReviewAnswerResult = ReviewAnswerResult.Unreachable

    private val nearMiss: ReviewAnswerResult = ReviewAnswerResult.Answered(ReviewVerdict.NearMiss)

    private val homeHint: ReviewHint =
        ReviewHint(words = listOf(ReviewHintWord(firstLetter = "h", letterCount = 4)))
}
