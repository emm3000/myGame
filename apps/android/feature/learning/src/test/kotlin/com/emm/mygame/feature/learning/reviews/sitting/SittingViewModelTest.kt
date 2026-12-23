package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.projection.FinishClock
import com.emm.mygame.core.projection.finishClockOf
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.nothingDueUntil
import com.emm.mygame.feature.learning.reviews.openReview
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SittingViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val nextDueAt: Instant = firstReadAt + 9.minutes

    @Test
    fun `the end counts the words had at the first try, of all the words answered`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, hadHome, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, missedCoffee, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, hadCoffee, reread = nothingDueUntil(nextDueAt))

        val end: ReviewUiState.SittingEnd? = viewModel.end().sitting

        assertEquals(1 to 2, end?.firstTryCount to end?.answeredCount)
    }

    @Test
    fun `a close answer counts as had`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, closeHome, reread = nothingDueUntil(nextDueAt))

        assertEquals(1, viewModel.end().sitting?.firstTryCount)
    }

    @Test
    fun `the reviews opened with none due count nothing`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(nothingDueUntil(nextDueAt))
        val viewModel: ReviewViewModel = openReview(learning)
        runCurrent()

        assertNull(viewModel.end().sitting)
    }

    @Test
    fun `a word missed and then had in one sitting is listed once`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnACoffeeMissedThenHad(learning)

        assertEquals(listOf("coffee"), viewModel.missedWords().map(ReviewUiState.MissedWord::word))
    }

    @Test
    fun `a missed word is listed with its meaning and the due instant of its last verdict`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnACoffeeMissedThenHad(learning)

        assertEquals(
            ReviewUiState.MissedWord(
                id = coffeeRecall.wordId,
                word = "coffee",
                gloss = "café",
                shown = null,
                remaining = 12.minutes,
                dueAt = firstReadAt + 12.minutes,
            ),
            viewModel.end().sitting?.missed?.firstOrNull(),
        )
    }

    @Test
    fun `a word had at the first try is not listed`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, hadHome, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(nextDueAt))

        assertEquals(listOf("coffee"), viewModel.missedWords().map(ReviewUiState.MissedWord::word))
    }

    @Test
    fun `a word due again is told by the phone's clock when that clock is wrong`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning, deviceNow = firstReadAt - 30.minutes)
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(nextDueAt))

        val missed: ReviewUiState.MissedWord? = viewModel.end().sitting?.missed?.single()

        assertEquals(1.minutes to firstReadAt - 29.minutes, missed?.remaining to missed?.dueAt)
    }

    @Test
    fun `a word that comes due adds a button and the end stays on screen`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, hadHome, reread = nothingDueUntil(nextDueAt))
        val before: ReviewUiState = viewModel.state.value
        learning.answerRead(dueAgainAt(nextDueAt))

        advanceTimeBy(9.minutes + 1.seconds)

        assertEquals((before as ReviewUiState.NothingDue).copy(isReviewDue = true), viewModel.state.value)
    }

    @Test
    fun `the end drawn again when a card comes due counts its wait from that instant`() = runTest {
        val minutesPastMidnight: Instant = Instant.parse("1970-01-02T00:05:00Z")
        val laterThatDay: Instant = Instant.parse("1970-01-02T08:00:00Z")
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        val missedUntilMorning: ReviewVerdict =
            ReviewVerdict.Wrong(word = "coffee", gloss = "café", dueAt = laterThatDay)
        answer(learning, viewModel, missedUntilMorning, reread = nothingDueUntil(minutesPastMidnight))
        learning.answerRead(dueAgainAt(minutesPastMidnight))

        advanceTimeBy(minutesPastMidnight - firstReadAt + 1.seconds)

        val missed: ReviewUiState.MissedWord = viewModel.missedWords().single()
        assertEquals(FinishClock.Day.Today, finishClockOf(missed.dueAt, missed.remaining, ZoneOffset.UTC).day)
    }

    @Test
    fun `a start tapped with no review due opens no new sitting`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learning)
        val shown: ReviewUiState = viewModel.state.value
        val readCount: Int = learning.readCount

        viewModel.onIntent(ReviewIntent.StartTapped)
        runCurrent()

        assertEquals(shown to readCount, viewModel.state.value to learning.readCount)
    }

    @Test
    fun `the end is still there after the screen is hidden and shown`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learning)
        viewModel.onIntent(ReviewIntent.ScreenHidden)
        advanceTimeBy(20.minutes)
        learning.answerRead(dueAgainAt(firstReadAt + 20.minutes))

        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf("café"), viewModel.missedWords().map(ReviewUiState.MissedWord::gloss))
        assertTrue(viewModel.end().isReviewDue)
    }

    @Test
    fun `the button stays after the screen is hidden and shown`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learning)
        learning.answerRead(dueAgainAt(nextDueAt))
        advanceTimeBy(9.minutes + 1.seconds)

        viewModel.onIntent(ReviewIntent.ScreenHidden)
        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()

        assertTrue(viewModel.end().isReviewDue)
    }

    @Test
    fun `a missed word's day is told from the instant the end is shown again`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learning)
        learning.answerRead(dueAgainAt(nextDueAt))
        advanceTimeBy(9.minutes + 1.seconds)
        viewModel.onIntent(ReviewIntent.ScreenHidden)
        advanceTimeBy(1.days)

        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()

        assertEquals(1.minutes - (1.days + 9.minutes + 1.seconds), viewModel.end().sitting?.missed?.single()?.remaining)
    }

    @Test
    fun `the button opens a new sitting, whose end counts only its own answers`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learning)
        learning.answerRead(dueNow(homeRecall))
        advanceTimeBy(9.minutes + 1.seconds)
        learning.answerRead(dueNow(homeRecall))

        viewModel.onIntent(ReviewIntent.StartTapped)
        answer(learning, viewModel, hadHome, reread = nothingDueUntil(nextDueAt + 9.minutes))

        assertEquals(
            endWithNoneMissed(wordCount = 1),
            viewModel.end().sitting,
        )
    }

    @Test
    fun `a near miss leaves a word its first try`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.NearMiss))
        runCurrent()
        viewModel.onIntent(ReviewIntent.AnswerChanged("hme"))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        answer(learning, viewModel, hadHome, reread = nothingDueUntil(nextDueAt))

        assertEquals(
            endWithNoneMissed(wordCount = 1),
            viewModel.end().sitting,
        )
    }

    @Test
    fun `a word had at the first try and missed later in the sitting still counts as had`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, hadCoffee, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(nextDueAt))

        assertEquals(
            endWithNoneMissed(wordCount = 1),
            viewModel.end().sitting,
        )
    }

    private fun TestScope.endedOnACoffeeMissedThenHad(learning: FakeLearningRepository): ReviewViewModel {
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, missedCoffee, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, hadCoffee, reread = nothingDueUntil(nextDueAt))
        return viewModel
    }

    private fun TestScope.endedOnAMissedCoffee(learning: FakeLearningRepository): ReviewViewModel {
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning)
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(nextDueAt))
        return viewModel
    }

    private fun dueAgainAt(readAt: Instant): ReviewsReadResult = ReviewsReadResult.Read(
        DueReviews(due = listOf(coffeeRecall), readFirst = emptyList(), nextDueAt = null, readAt = readAt),
    )
}
