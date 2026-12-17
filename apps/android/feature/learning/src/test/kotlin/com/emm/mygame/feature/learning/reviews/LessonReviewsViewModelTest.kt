package com.emm.mygame.feature.learning.reviews

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonReviewsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val lessonOne: DealtReviews = DealtReviews.OfLesson(LessonId("lesson-1"))

    private val homeDueAgainAt: Instant = firstReadAt + 1.minutes

    private val wrongHome: ReviewAnswerResult =
        ReviewAnswerResult.Answered(ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = homeDueAgainAt))

    private fun dueBefore(nextDueAt: Instant, vararg due: DueReview): ReviewsReadResult = ReviewsReadResult.Read(
        DueReviews(due = due.toList(), readFirst = emptyList(), nextDueAt = nextDueAt, readAt = firstReadAt),
    )

    private fun TestScope.openLessonOne(): ReviewViewModel {
        val viewModel: ReviewViewModel = openReview(learning, dealt = lessonOne)
        runCurrent()
        return viewModel
    }

    private suspend fun TestScope.endedWithCoffeeStillDue(): ReviewViewModel {
        learning.answerRead(dueNow(coffeeRecall, homeRecall))
        learning.answerRead(dueBefore(homeDueAgainAt, coffeeRecall))
        learning.answerReview(wrongHome)
        val viewModel: ReviewViewModel = openReview(learning, dealt = lessonOne)
        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("house"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { step: ReviewUiState.ReviewStep -> step is ReviewUiState.ReviewStep.Wrong }
            viewModel.onIntent(ReviewIntent.NextTapped)
            cancelAndIgnoreRemainingEvents()
        }
        runCurrent()
        return viewModel
    }

    @Test
    fun `the third part deals only this lesson's due reviews, with others due`() = runTest {
        learning.answerRead(dueNow(coffeeRecall, homeRecall, schoolRecognition))

        val dealt: ReviewUiState.Reviewing = openLessonOne().state.value as ReviewUiState.Reviewing

        assertEquals(homeRecall.wordId to 2, dealt.card.wordId to dealt.dueCount)
    }

    @Test
    fun `it ends when none of them is due`() = runTest {
        val viewModel: ReviewViewModel = endedWithCoffeeStillDue()

        assertEquals(ReviewUiState.NothingDue::class, viewModel.state.value::class)
    }

    @Test
    fun `another lesson's word coming due offers no more reviews`() = runTest {
        val viewModel: ReviewViewModel = endedWithCoffeeStillDue()
        learning.answerRead(dueBefore(homeDueAgainAt + 9.minutes, coffeeRecall))

        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(false, (viewModel.state.value as? ReviewUiState.NothingDue)?.isReviewDue)
    }

    @Test
    fun `a missed word of the lesson coming due again offers the reviews`() = runTest {
        val viewModel: ReviewViewModel = endedWithCoffeeStillDue()
        learning.answerRead(dueNow(coffeeRecall, homeRecall))

        advanceTimeBy(1.minutes)
        runCurrent()

        assertTrue((viewModel.state.value as ReviewUiState.NothingDue).isReviewDue)
    }
}
