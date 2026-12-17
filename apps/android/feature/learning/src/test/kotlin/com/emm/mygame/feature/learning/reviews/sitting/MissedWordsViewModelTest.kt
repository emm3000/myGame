package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.nothingDueUntil
import com.emm.mygame.feature.learning.reviews.openReview
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class MissedWordsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private fun TestScope.endedOnHomeAndCoffeeMissed(coffee: ReviewVerdict = missedCoffee): ReviewViewModel {
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning, words = words)
        answer(learning, viewModel, missedHome, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, coffee, reread = nothingDueUntil(firstReadAt + 9.minutes))
        return viewModel
    }

    private fun coffeeBackIn(wait: Duration): ReviewVerdict =
        ReviewVerdict.Wrong(word = "coffee", gloss = "café", dueAt = firstReadAt + wait)

    private fun ReviewViewModel.glossesAndWords(): List<Pair<String, String?>> =
        missedWords().map { missed: ReviewUiState.MissedWord -> missed.gloss to missed.word }

    private fun ReviewViewModel.sentences(): List<String?> = missedWords().map { missed: ReviewUiState.MissedWord ->
        missed.shown?.sentence?.joinToString(separator = "") { piece -> piece.span.text }
    }

    @Test
    fun `a missed word that GET words sends shows its sentence and is practiced`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))

        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        assertEquals(listOf("She goes home at six.", "He drinks coffee at nine."), viewModel.sentences())
        assertEquals(
            ReviewUiState.EndWayOn.Practice(listOf(homeRecall.wordId, coffeeRecall.wordId)),
            viewModel.end().wayOn,
        )
    }

    @Test
    fun `a missed word that is due again shows its meaning alone and is not practiced`() = runTest {
        words.answerWords(wordsSent(sentHome))

        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        assertEquals("café" to null, viewModel.missedWords().last().let { missed -> missed.gloss to missed.shown })
        assertEquals(ReviewUiState.EndWayOn.Practice(listOf(homeRecall.wordId)), viewModel.end().wayOn)
    }

    @Test
    fun `when GET words fails, the end still names the missed words, with no practice`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)

        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        assertEquals(listOf("home", "coffee"), viewModel.missedWords().map(ReviewUiState.MissedWord::word))
        assertFalse(viewModel.end().wayOn is ReviewUiState.EndWayOn.Practice)
    }

    @Test
    fun `the end names the missed words while GET words is on its way`() = runTest {
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        assertEquals(listOf("home", "coffee"), viewModel.missedWords().map(ReviewUiState.MissedWord::word))
        assertEquals(ReviewUiState.EndWayOn.Reading, viewModel.end().wayOn)
    }

    @Test
    fun `the end reads the words again when it is shown again`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()
        viewModel.onIntent(ReviewIntent.ScreenHidden)
        words.answerWords(wordsSent(sentCoffee))

        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf(null, "He drinks coffee at nine."), viewModel.sentences())
    }

    @Test
    fun `a missed word that comes due while the end is open loses its sentence`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed(coffee = coffeeBackIn(20.minutes))
        learning.answerRead(dueNow(homeRecall))
        words.answerWords(wordsSent(sentCoffee))

        advanceTimeBy(9.minutes + 1.seconds)

        assertEquals(
            listOf(null, "He drinks coffee at nine.") to true,
            viewModel.sentences() to viewModel.end().isReviewDue,
        )
    }

    @Test
    fun `the last missed word to come due while the end is open loses its sentence too`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning, words = words)
        answer(learning, viewModel, missedHome, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, coffeeBackIn(3.minutes), reread = nothingDueUntil(firstReadAt + 1.minutes))
        learning.answerRead(dueNow(homeRecall))
        words.answerWords(wordsSent(sentCoffee))
        advanceTimeBy(1.minutes + 1.seconds)
        val whileOneIsDue: List<String?> = viewModel.sentences()

        words.answerWords(wordsSent())
        advanceTimeBy(3.minutes)

        assertEquals(
            listOf(null, "He drinks coffee at nine.") to listOf(null, null),
            whileOneIsDue to viewModel.sentences(),
        )
        assertFalse(viewModel.end().wayOn is ReviewUiState.EndWayOn.Practice)
    }

    @Test
    fun `a missed word that came due while the end was hidden is withheld before the words are read again`() =
        runTest {
            words.answerWords(wordsSent(sentCoffee, sentHome))
            val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()
            viewModel.onIntent(ReviewIntent.ScreenHidden)
            advanceTimeBy(2.minutes)

            viewModel.onIntent(ReviewIntent.ScreenShown)
            runCurrent()

            assertEquals(listOf(null, null), viewModel.sentences())
            assertFalse(viewModel.end().wayOn is ReviewUiState.EndWayOn.Practice)
        }

    @Test
    fun `a missed word is withheld by the server's clock when the phone's is behind`() = runTest {
        words.answerWords(wordsSent(sentCoffee))
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel =
            openReview(learning, deviceNow = firstReadAt - 30.minutes, words = words)
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(firstReadAt + 9.minutes))
        val whileNotDue: List<String?> = viewModel.sentences()
        viewModel.onIntent(ReviewIntent.ScreenHidden)
        advanceTimeBy(2.minutes)

        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf("He drinks coffee at nine.") to listOf(null), whileNotDue to viewModel.sentences())
    }

    @Test
    fun `a missed word that comes due while the end is open is withheld before the words are read again`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(listOf(null, null), viewModel.sentences())
        assertFalse(viewModel.end().wayOn is ReviewUiState.EndWayOn.Practice)
    }

    @Test
    fun `a missed word that comes due is withheld while the words are still being read for the one before`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed(coffee = coffeeBackIn(3.minutes))

        advanceTimeBy(3.minutes + 1.seconds)

        assertEquals(listOf("casa" to null, "café" to null), viewModel.glossesAndWords())
    }

    @Test
    fun `a missed word that is due again is listed without its English word`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(listOf("casa" to null, "café" to null), viewModel.glossesAndWords())
    }

    @Test
    fun `a missed word that GET words leaves out is listed without its English word`() = runTest {
        words.answerWords(wordsSent(sentHome))

        assertEquals(listOf("casa" to "home", "café" to null), endedOnHomeAndCoffeeMissed().glossesAndWords())
    }

    @Test
    fun `when GET words fails, a missed word that is due again has no English word`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(listOf("casa" to null, "café" to null), viewModel.glossesAndWords())
    }

    @Test
    fun `the end reads no words while it is hidden`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()

        viewModel.onIntent(ReviewIntent.ScreenHidden)
        advanceTimeBy(9.minutes)

        assertEquals(1, words.readCount)
    }

    @Test
    fun `a new sitting stops the read of the words of the one before it`() = runTest {
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()
        learning.answerRead(dueNow(homeRecall))
        advanceTimeBy(9.minutes + 1.seconds)
        learning.answerRead(dueNow(coffeeRecall))
        viewModel.onIntent(ReviewIntent.StartTapped)
        runCurrent()
        words.answerWords(wordsSent(sentCoffee, sentHome))
        runCurrent()

        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(firstReadAt + 30.minutes))

        assertEquals(listOf<String?>("He drinks coffee at nine."), viewModel.sentences())
    }

    @Test
    fun `a new sitting shows no sentence read for the one before it`() = runTest {
        words.answerWords(wordsSent(sentCoffee, sentHome))
        val viewModel: ReviewViewModel = endedOnHomeAndCoffeeMissed()
        learning.answerRead(dueNow(homeRecall))
        words.answerWords(wordsSent(sentCoffee))
        advanceTimeBy(9.minutes + 1.seconds)
        learning.answerRead(dueNow(coffeeRecall))

        viewModel.onIntent(ReviewIntent.StartTapped)
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(firstReadAt + 30.minutes))

        assertEquals(listOf<String?>(null), viewModel.sentences())
    }

    @Test
    fun `the reviews opened with none due read no words`() = runTest {
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        openReview(learning, words = words)
        runCurrent()

        assertEquals(0, words.readCount)
    }

    @Test
    fun `the third part of a lesson practices its missed words too`() = runTest {
        words.answerWords(wordsSent(sentHome))
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        val viewModel: ReviewViewModel =
            openReview(learning, dealt = DealtReviews.OfLesson(LessonId("lesson-1")), words = words)

        answer(learning, viewModel, missedHome, reread = nothingDueUntil(firstReadAt + 9.minutes))

        assertEquals(ReviewUiState.EndWayOn.Practice(listOf(homeRecall.wordId)), viewModel.end().wayOn)
    }
}
