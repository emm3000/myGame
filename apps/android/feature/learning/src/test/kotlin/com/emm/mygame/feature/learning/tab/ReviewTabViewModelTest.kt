package com.emm.mygame.feature.learning.tab

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.ReviewFormatCounts
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.testing.reviewsStepOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ReviewTabViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val caughtUp: LearnerNextStep = LearnerNextStep.CaughtUp(text = null)

    private val mixedFormats: ReviewFormatCounts = ReviewFormatCounts(recognition = 3, recall = 13, sentence = 8)

    @Test
    fun `every open text is listed, newest first`() = runTest {
        val viewModel: ReviewTabViewModel =
            reading(learnerOf(reviewsStepOf(count = 2), texts = listOf(newestText, oldestText)))

        assertEquals(
            listOf("A Bug Before the Deadline", "A New Course"),
            contentOf(viewModel).texts.map(ReviewTabUiState.TextRow::title),
        )
    }

    @Test
    fun `with more than five due, each format the server sent is counted`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 24, formats = mixedFormats)))

        assertEquals(
            listOf(
                ReviewTabUiState.FormatCount(ReviewTabUiState.Format.Heard, count = 3),
                ReviewTabUiState.FormatCount(ReviewTabUiState.Format.Typed, count = 13),
                ReviewTabUiState.FormatCount(ReviewTabUiState.Format.WholeSentence, count = 8),
            ),
            dueOf(viewModel).formats,
        )
    }

    @Test
    fun `a format with none due is left out`() = runTest {
        val noneTyped: ReviewFormatCounts = ReviewFormatCounts(recognition = 4, recall = 0, sentence = 2)
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 6, formats = noneTyped)))

        assertEquals(
            listOf(ReviewTabUiState.Format.Heard, ReviewTabUiState.Format.WholeSentence),
            dueOf(viewModel).formats.map(ReviewTabUiState.FormatCount::format),
        )
    }

    @Test
    fun `with five due, no format is counted`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 5)))

        assertEquals(emptyList<ReviewTabUiState.FormatCount>(), dueOf(viewModel).formats)
    }

    @Test
    fun `the reviews due lead to the first lesson whose words are unread`() = runTest {
        val viewModel: ReviewTabViewModel =
            reading(learnerOf(reviewsStepOf(count = 5, readFirst = listOf(unreadLesson))))

        assertEquals(unreadLesson, dueOf(viewModel).readFirst)
    }

    @Test
    fun `with none due, the next review is counted down between reads`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 2.hours))

        advanceTimeBy(30.minutes)
        runCurrent()

        assertEquals(
            ReviewTabUiState.Reviews.NoneDue(
                ReviewTabUiState.NextReview(remaining = 90.minutes, at = readInstant + 2.hours),
            ),
            contentOf(viewModel).reviews,
        )
    }

    @Test
    fun `the next review is told on the phone's clock when that clock runs ahead`() = runTest {
        val viewModel: ReviewTabViewModel = reading(
            learnerOf(caughtUp, nextDueAt = readInstant + 2.hours),
            deviceStart = readInstant + 10.minutes,
        )

        assertEquals(
            ReviewTabUiState.Reviews.NoneDue(
                ReviewTabUiState.NextReview(remaining = 2.hours, at = readInstant + 2.hours + 10.minutes),
            ),
            contentOf(viewModel).reviews,
        )
    }

    @Test
    fun `a learner with no word in review is told so`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = null))

        assertEquals(ReviewTabUiState.Reviews.NoWords, contentOf(viewModel).reviews)
    }

    @Test
    fun `a review that comes due is read while the tab is open`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 1))))

        advanceTimeBy(5.minutes + 1.seconds)
        runCurrent()

        assertEquals(1, dueOf(viewModel).count)
    }

    @Test
    fun `a hidden tab reads nothing`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))

        viewModel.onIntent(ReviewTabIntent.ScreenHidden)
        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `a learner back from the reviews keeps the tab drawn while it is read again`() = runTest {
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))
        viewModel.onIntent(ReviewTabIntent.ScreenHidden)

        viewModel.onIntent(ReviewTabIntent.ScreenShown)
        runCurrent()

        assertEquals(2 to 2, learner.readCount to dueOf(viewModel).count)
    }

    @Test
    fun `a failed first read offers the retry, and the retry reads again`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: ReviewTabViewModel = shown()
        val failed: ReviewTabUiState = viewModel.state.value

        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 2))))
        viewModel.onIntent(ReviewTabIntent.RetryTapped)
        runCurrent()

        assertEquals(ReviewTabUiState.Failed to 2, failed to dueOf(viewModel).count)
    }

    @Test
    fun `the first three words to work on are drawn in the api's order, with how many are kept`() = runTest {
        answerWords(learnerWordsOf(deadline, reason, bug, schedule, keptCount = 2))
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))

        assertEquals(
            ReviewTabUiState.ToWorkOn.Listed(
                words = listOf(
                    ReviewTabUiState.MissedWord("deadline", missedCount = 4, reviewCount = 6),
                    ReviewTabUiState.MissedWord("reason", missedCount = 3, reviewCount = 5),
                    ReviewTabUiState.MissedWord("bug", missedCount = 2, reviewCount = 6),
                ),
                keptCount = 2,
            ),
            contentOf(viewModel).toWorkOn,
        )
    }

    @Test
    fun `the reviews and the texts are drawn before the words are read`() = runTest {
        val viewModel: ReviewTabViewModel =
            reading(learnerOf(reviewsStepOf(count = 2), texts = listOf(newestText)))

        assertEquals(listOf(1, 2, 1, null), listOf(words.readCount) + drawnBesideNoWords(viewModel))
    }

    @Test
    fun `a failed read of the words leaves the reviews and the texts on Review`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel =
            reading(learnerOf(reviewsStepOf(count = 2), texts = listOf(newestText)))

        assertEquals(
            listOf(1, 2, 1, ReviewTabUiState.ToWorkOn.Unreachable),
            listOf(words.readCount) + drawnBesideNoWords(viewModel),
        )
    }

    @Test
    fun `words that could not be read are read again a minute later`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))
        answerWords(learnerWordsOf(deadline))

        advanceTimeBy(1.minutes + 1.seconds)
        runCurrent()

        assertEquals(listOf("deadline"), wordsShown(viewModel))
    }

    @Test
    fun `a learner back on Review sees the words as they are now`() = runTest {
        answerWords(learnerWordsOf(deadline, reason))
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))
        val shownFirst: List<String>? = wordsShown(viewModel)
        viewModel.onIntent(ReviewTabIntent.ScreenHidden)
        answerWords(learnerWordsOf(reason))

        viewModel.onIntent(ReviewTabIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf(listOf("deadline", "reason"), listOf("reason")), listOf(shownFirst, wordsShown(viewModel)))
    }

    @Test
    fun `no word to work on is drawn from the due instant until the words are read again`() = runTest {
        answerWords(learnerWordsOf(deadline))
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 1))))

        advanceTimeBy(5.minutes + 1.seconds)
        runCurrent()

        assertEquals(1 to ReviewTabUiState.ToWorkOn.Reading, dueOf(viewModel).count to contentOf(viewModel).toWorkOn)
    }

    @Test
    fun `a learner back on Review before any word comes due keeps the words while they are read again`() = runTest {
        answerWords(learnerWordsOf(deadline))
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        viewModel.onIntent(ReviewTabIntent.ScreenHidden)

        viewModel.onIntent(ReviewTabIntent.ScreenShown)
        runCurrent()

        assertEquals(2 to listOf("deadline"), words.readCount to wordsShown(viewModel))
    }

    @Test
    fun `a learner back on Review after a word came due sees no word until they are read again`() = runTest {
        answerWords(learnerWordsOf(deadline))
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        viewModel.onIntent(ReviewTabIntent.ScreenHidden)
        advanceTimeBy(6.minutes)

        viewModel.onIntent(ReviewTabIntent.ScreenShown)
        runCurrent()

        assertEquals(ReviewTabUiState.ToWorkOn.Reading, contentOf(viewModel).toWorkOn)
    }

    @Test
    fun `on a phone whose clock runs ahead, the words stay until the server's due instant`() = runTest {
        answerWords(learnerWordsOf(deadline))
        val viewModel: ReviewTabViewModel = reading(
            learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes),
            deviceStart = readInstant + 10.minutes,
        )

        advanceTimeBy(4.minutes)
        runCurrent()

        assertEquals(listOf("deadline"), wordsShown(viewModel))
    }

    @Test
    fun `a tap on try again reads the words at once`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))
        answerWords(learnerWordsOf(deadline))

        viewModel.onIntent(ReviewTabIntent.RetryTapped)
        runCurrent()

        assertEquals(2 to listOf("deadline"), words.readCount to wordsShown(viewModel))
    }

    @Test
    fun `a tap on try again draws the reading until the answer`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))

        viewModel.onIntent(ReviewTabIntent.RetryTapped)
        runCurrent()

        assertEquals(ReviewTabUiState.ToWorkOn.Reading, contentOf(viewModel).toWorkOn)
    }

    @Test
    fun `with both reads failing, the words are asked for once a minute`() = runTest {
        shown()

        failBothReadsForFourMinutes()

        assertEquals(5, words.readCount)
    }

    @Test
    fun `with both reads failing after a first answer, the words are asked for once a minute`() = runTest {
        answerWords(learnerWordsOf(deadline))
        reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        advanceTimeBy(5.minutes)
        runCurrent()

        failBothReadsForFourMinutes()

        assertEquals(1 + 5, words.readCount)
    }

    @Test
    fun `a read of the words still in flight at the due instant is sent again`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 90.seconds))
        advanceTimeBy(61.seconds)
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 1))))

        advanceTimeBy(30.seconds)
        runCurrent()

        assertEquals(3 to 1, words.readCount to dueOf(viewModel).count)
    }

    @Test
    fun `the retry of a tab that read nothing tells no failed read while the words are awaited`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = shown()
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 2))))

        viewModel.onIntent(ReviewTabIntent.RetryTapped)
        runCurrent()

        assertEquals(null, contentOf(viewModel).toWorkOn)
    }

    @Test
    fun `the retry of a tab that read nothing reads the words at once too`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = shown()
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 2))))
        answerWords(learnerWordsOf(deadline))

        viewModel.onIntent(ReviewTabIntent.RetryTapped)
        runCurrent()

        assertEquals(listOf("deadline"), wordsShown(viewModel))
    }

    @Test
    fun `the words to work on are read again each time the tab reads the learner again`() = runTest {
        answerWords(learnerWordsOf(deadline))
        reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 1))))
        answerWords(learnerWordsOf(deadline))

        advanceTimeBy(5.minutes + 1.seconds)
        runCurrent()

        assertEquals(2 to 2, learner.readCount to words.readCount)
    }

    @Test
    fun `a word that came due while the tab stayed open is no longer listed`() = runTest {
        answerWords(learnerWordsOf(deadline, reason))
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 1))))
        answerWords(learnerWordsOf(reason, keptCount = 1))

        advanceTimeBy(5.minutes + 1.seconds)
        runCurrent()

        assertEquals(listOf("reason"), wordsShown(viewModel))
    }

    @Test
    fun `a read again of the words that fails at the due instant says so and draws no word`() = runTest {
        answerWords(learnerWordsOf(deadline))
        val viewModel: ReviewTabViewModel = reading(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        learner.answerRead(LearnerReadResult.Read(learnerOf(reviewsStepOf(count = 1))))
        words.answerWords(LearnerWordsResult.Unreachable)

        advanceTimeBy(5.minutes + 1.seconds)
        runCurrent()

        assertEquals(
            1 to ReviewTabUiState.ToWorkOn.Unreachable,
            dueOf(viewModel).count to contentOf(viewModel).toWorkOn,
        )
    }

    @Test
    fun `a hidden tab stops reading the words`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewTabViewModel = reading(learnerOf(reviewsStepOf(count = 2)))

        viewModel.onIntent(ReviewTabIntent.ScreenHidden)
        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(1, words.readCount)
    }

    private fun TestScope.failBothReadsForFourMinutes() {
        repeat(10) { words.answerWords(LearnerWordsResult.Unreachable) }
        repeat(4) {
            advanceTimeBy(5.seconds)
            learner.answerRead(LearnerReadResult.Unreachable)
            advanceTimeBy(1.minutes)
            runCurrent()
        }
    }

    @Test
    fun `the talk's button is not drawn while loading, so its 30 days do not start`() = runTest {
        shown()

        assertEquals(emptyList<Instant>(), talks.periodStarts)
    }

    @Test
    fun `the first draw of the talk's button starts its 30 days by the phone's clock, once`() = runTest {
        reading(learnerOf(caughtUp, nextDueAt = readInstant + 2.hours), deviceStart = readInstant + 5.minutes)

        advanceTimeBy(30.minutes)
        runCurrent()

        assertEquals(listOf(readInstant + 5.minutes), talks.periodStarts)
    }

    @Test
    fun `a failed read draws the talk's button too, so its 30 days start`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)

        shown()

        assertEquals(listOf(readInstant), talks.periodStarts)
    }

    private fun answerWords(read: LearnerWords) {
        words.answerWords(LearnerWordsResult.Read(read))
    }

    private fun wordsShown(viewModel: ReviewTabViewModel): List<String>? =
        (contentOf(viewModel).toWorkOn as? ReviewTabUiState.ToWorkOn.Listed)
            ?.words
            ?.map(ReviewTabUiState.MissedWord::word)

    private fun drawnBesideNoWords(viewModel: ReviewTabViewModel): List<Any?> =
        listOf(dueOf(viewModel).count, contentOf(viewModel).texts.size, contentOf(viewModel).toWorkOn)

    private fun TestScope.reading(read: LearnerSnapshot, deviceStart: Instant = readInstant): ReviewTabViewModel {
        learner.answerRead(LearnerReadResult.Read(read))
        return shown(deviceStart)
    }

    private fun TestScope.shown(deviceStart: Instant = readInstant): ReviewTabViewModel {
        val viewModel = ReviewTabViewModel(learner, words, talks, TestClock(testScheduler, deviceStart))
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
        viewModel.onIntent(ReviewTabIntent.ScreenShown)
        runCurrent()
        return viewModel
    }

    private fun contentOf(viewModel: ReviewTabViewModel): ReviewTabUiState.Content =
        viewModel.state.value as ReviewTabUiState.Content

    private fun dueOf(viewModel: ReviewTabViewModel): ReviewTabUiState.Reviews.Due =
        contentOf(viewModel).reviews as ReviewTabUiState.Reviews.Due
}
