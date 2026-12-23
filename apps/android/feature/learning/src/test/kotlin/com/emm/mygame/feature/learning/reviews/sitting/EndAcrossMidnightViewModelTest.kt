package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.projection.FinishClock
import com.emm.mygame.core.projection.finishClockOf
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.nothingDueUntil
import com.emm.mygame.feature.learning.reviews.openReview
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EndAcrossMidnightViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val midnight: Instant = Instant.parse("1970-01-02T00:00:00Z")

    private val inTheMorning: Instant = Instant.parse("1970-01-02T08:00:00Z")

    private fun TestScope.endedOnCoffeeDueAt(
        dueAt: Instant,
        deviceNow: Instant = firstReadAt,
        zone: ZoneId = ZoneOffset.UTC,
    ): ReviewViewModel {
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning, deviceNow = deviceNow, words = words, zone = zone)
        val missed: ReviewVerdict = ReviewVerdict.Wrong(word = "coffee", gloss = "café", dueAt = dueAt)
        answer(learning, viewModel, missed, reread = nothingDueUntil(dueAt))
        return viewModel
    }

    private fun ReviewViewModel.coffeeDay(zone: ZoneId = ZoneOffset.UTC): FinishClock.Day {
        val coffee: ReviewUiState.MissedWord = missedWords().single()
        return finishClockOf(coffee.dueAt, coffee.remaining, zone).day
    }

    @Test
    fun `an end left open across midnight says today for a word due today`() = runTest {
        val viewModel: ReviewViewModel = endedOnCoffeeDueAt(inTheMorning)
        assertEquals(FinishClock.Day.Tomorrow, viewModel.coffeeDay())

        advanceTimeBy(midnight - firstReadAt + 1.seconds)

        assertEquals(FinishClock.Day.Today, viewModel.coffeeDay())
    }

    @Test
    fun `an end left open for two midnights says today on the second`() = runTest {
        val viewModel: ReviewViewModel = endedOnCoffeeDueAt(inTheMorning + 1.days)

        advanceTimeBy(midnight - firstReadAt + 1.seconds)
        val afterTheFirst: FinishClock.Day = viewModel.coffeeDay()
        advanceTimeBy(1.days)

        assertEquals(FinishClock.Day.Tomorrow to FinishClock.Day.Today, afterTheFirst to viewModel.coffeeDay())
    }

    @Test
    fun `the day changes at the midnight of the learner's zone`() = runTest {
        val fiveBehind: ZoneId = ZoneId.of("-05:00")
        val localMidnight: Instant = Instant.parse("1970-01-01T05:00:00Z")
        val viewModel: ReviewViewModel = endedOnCoffeeDueAt(localMidnight + 9.hours, zone = fiveBehind)

        advanceTimeBy(localMidnight - firstReadAt - 1.seconds)
        val before: FinishClock.Day = viewModel.coffeeDay(fiveBehind)
        advanceTimeBy(2.seconds)

        assertEquals(FinishClock.Day.Tomorrow to FinishClock.Day.Today, before to viewModel.coffeeDay(fiveBehind))
    }

    @Test
    fun `the day changes at the phone's midnight when the phone's clock is wrong`() = runTest {
        val anHourAhead: Instant = firstReadAt + 1.hours
        val viewModel: ReviewViewModel = endedOnCoffeeDueAt(inTheMorning, deviceNow = anHourAhead)

        advanceTimeBy(midnight - anHourAhead + 1.seconds)

        assertEquals(FinishClock.Day.Today, viewModel.coffeeDay())
    }

    @Test
    fun `words still being read at midnight are drawn once they arrive, with no second read`() = runTest {
        val viewModel: ReviewViewModel = endedOnCoffeeDueAt(inTheMorning)

        advanceTimeBy(midnight - firstReadAt + 1.seconds)
        words.answerWords(wordsSent(sentCoffee))
        runCurrent()

        assertEquals(sentCoffee.sentence to 1, viewModel.missedWords().single().shown?.sentence to words.readCount)
    }

    @Test
    fun `a hidden end is not drawn again at midnight`() = runTest {
        val viewModel: ReviewViewModel = endedOnCoffeeDueAt(inTheMorning)
        val whenHidden: ReviewUiState = viewModel.state.value
        viewModel.onIntent(ReviewIntent.ScreenHidden)

        advanceTimeBy(midnight - firstReadAt + 1.seconds)

        assertEquals(whenHidden, viewModel.state.value)
    }
}
