package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.sentence.homeSentence
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class ReviewTypingWhileHintedViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val learning = FakeLearningRepository()

    @Test
    fun `keeps the letters typed while a recall's hint is awaited once it arrives`() = runTest {
        val viewModel: ReviewViewModel = awaitHintOn(homeRecall, typed = "h")

        viewModel.onIntent(ReviewIntent.AnswerChanged("ho"))
        learning.answerHint(ReviewHintResult.Hinted(homeHint))
        runCurrent()

        assertEquals("ho", viewModel.typed)
        assertEquals(homeHint, viewModel.reviewing.card.hint)
    }

    @Test
    fun `keeps the letters typed while a recall's hint is awaited once it is cut`() = runTest {
        val viewModel: ReviewViewModel = awaitHintOn(homeRecall, typed = "h")

        viewModel.onIntent(ReviewIntent.AnswerChanged("ho"))
        learning.answerHint(ReviewHintResult.Unreachable)
        runCurrent()

        assertEquals("ho", viewModel.typed)
        assertEquals(ReviewUiState.ReviewStep.Unreachable, viewModel.reviewing.step)
    }

    @Test
    fun `keeps the letters typed while a sentence's hint is awaited once it arrives`() = runTest {
        val viewModel: ReviewViewModel = awaitHintOn(homeSentence, typed = "When")

        viewModel.onIntent(ReviewIntent.AnswerChanged("When do"))
        learning.answerHint(ReviewHintResult.Hinted(homeHint))
        runCurrent()

        assertEquals("When do", viewModel.typed)
        assertEquals(homeHint, viewModel.reviewing.card.hint)
    }

    @Test
    fun `keeps the letters typed while a sentence's hint is awaited once it is cut`() = runTest {
        val viewModel: ReviewViewModel = awaitHintOn(homeSentence, typed = "When")

        viewModel.onIntent(ReviewIntent.AnswerChanged("When do"))
        learning.answerHint(ReviewHintResult.Unreachable)
        runCurrent()

        assertEquals("When do", viewModel.typed)
        assertEquals(ReviewUiState.ReviewStep.Unreachable, viewModel.reviewing.step)
    }

    @Test
    fun `changes nothing typed while the answer is checked`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall, typed = "home")
        viewModel.onIntent(ReviewIntent.CheckTapped)

        viewModel.onIntent(ReviewIntent.AnswerChanged("homes"))

        assertEquals(ReviewUiState.ReviewStep.Checking, viewModel.reviewing.step)
        assertEquals("home", viewModel.typed)
    }

    @Test
    fun `changes nothing typed once the answer is rated`() = runTest {
        val viewModel: ReviewViewModel = openOn(homeRecall, typed = "house")
        learning.answerReview(ReviewAnswerResult.Answered(wrongHome))
        learning.answerRead(dueNow())
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()

        viewModel.onIntent(ReviewIntent.AnswerChanged("home"))

        assertEquals(ReviewUiState.ReviewStep.Wrong(correct = "home"), viewModel.reviewing.step)
        assertEquals("house", viewModel.typed)
    }

    @Test
    fun `sends nothing else while a hint is awaited, and loses no letter`() = runTest {
        val viewModel: ReviewViewModel = awaitHintOn(homeSentence, typed = "When")
        viewModel.onIntent(ReviewIntent.AnswerChanged("When do"))

        viewModel.onIntent(ReviewIntent.CheckTapped)
        viewModel.onIntent(ReviewIntent.GradeTapped(SentenceGrade.Close))
        viewModel.onIntent(ReviewIntent.HintTapped)
        runCurrent()

        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
        assertEquals(emptyList<FakeLearningRepository.GradeRequest>(), learning.grades)
        assertEquals(listOf(homeSentence.wordId), learning.hints)
        assertEquals(ReviewUiState.ReviewStep.Hinting, viewModel.reviewing.step)
        assertEquals("When do", viewModel.typed)
    }

    @Test
    fun `holds the card a hint was asked on until the hint comes back`() = runTest {
        val viewModel: ReviewViewModel = awaitHintOn(homeRecall, typed = "h")

        viewModel.onIntent(ReviewIntent.NextTapped)
        viewModel.onIntent(ReviewIntent.RetryTapped)
        viewModel.onIntent(ReviewIntent.ScreenHidden)
        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()
        learning.answerHint(ReviewHintResult.Hinted(homeHint))
        runCurrent()

        assertEquals(homeRecall.wordId, viewModel.reviewing.card.wordId)
        assertEquals(homeHint, viewModel.reviewing.card.hint)
        assertEquals("h", viewModel.typed)
    }

    private fun TestScope.awaitHintOn(due: DueReview, typed: String): ReviewViewModel {
        val viewModel: ReviewViewModel = openOn(due, typed)
        viewModel.onIntent(ReviewIntent.HintTapped)
        runCurrent()
        assertEquals(ReviewUiState.ReviewStep.Hinting, viewModel.reviewing.step)
        return viewModel
    }

    private fun TestScope.openOn(due: DueReview, typed: String): ReviewViewModel {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(due, coffeeRecall))
        runCurrent()
        viewModel.onIntent(ReviewIntent.WriteTapped)
        viewModel.onIntent(ReviewIntent.AnswerChanged(typed))
        return viewModel
    }

    private val ReviewViewModel.reviewing: ReviewUiState.Reviewing
        get() = state.value as ReviewUiState.Reviewing

    private val ReviewViewModel.typed: String?
        get() = when (val card: ReviewUiState.ReviewCard = reviewing.card) {
            is ReviewUiState.ReviewCard.Recognition -> null
            is ReviewUiState.ReviewCard.Recall -> card.typed
            is ReviewUiState.ReviewCard.Sentence -> card.typed
        }

    private val homeHint = ReviewHint(words = listOf(ReviewHintWord(firstLetter = "h", letterCount = 4)))

    private val wrongHome: ReviewVerdict =
        ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt + 1.minutes)
}
