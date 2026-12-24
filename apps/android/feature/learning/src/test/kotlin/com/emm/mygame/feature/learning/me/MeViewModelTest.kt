package com.emm.mygame.feature.learning.me

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.feature.learning.tab.readInstant
import com.emm.mygame.feature.learning.words.LearnedWord
import com.emm.mygame.feature.learning.words.WordGroup
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class MeViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    @Test
    fun `for one word in each standing, Can read, Can name and Learned each count 1 and no other is counted`() =
        runTest {
            val oneInEach: List<LearnerWords.Word> = WordStanding.entries.map(::wordIn)

            val viewModel: MeViewModel = reading(wordsOf(*oneInEach.toTypedArray()))

            assertEquals(
                mapOf(
                    WordGroup.CanRead to 1,
                    WordGroup.CanName to 1,
                    WordGroup.Learned to 1,
                ),
                countsOf(viewModel),
            )
        }

    @Test
    fun `a kept word is counted in its standing`() = runTest {
        val viewModel: MeViewModel = reading(
            wordsOf(
                wordIn(WordStanding.Recall),
                wordIn(WordStanding.Hold),
                wordIn(WordStanding.Retained),
                keptCounts = LearnerWords.KeptCounts(recall = 10, hold = 20, retained = 30),
            ),
        )

        assertEquals(
            mapOf(
                WordGroup.CanRead to 11,
                WordGroup.CanName to 21,
                WordGroup.Learned to 31,
            ),
            countsOf(viewModel),
        )
    }

    @Test
    fun `the words to work on count the ones listed and the ones kept`() = runTest {
        val listed: LearnerWords.Word = wordIn(WordStanding.Recognize)

        val viewModel: MeViewModel = reading(wordsOf(listed, toWorkOn = listOf(listed), toWorkOnKeptCount = 2))

        assertEquals(mapOf(WordGroup.ToWorkOn to 3), countsOf(viewModel))
    }

    @Test
    fun `the two words on top are the last learned, in the api's order and in their sentences`() = runTest {
        val viewModel: MeViewModel =
            reading(wordsOf(example, pickUp, wordIn(WordStanding.Retained), learnedLast = listOf(pickUp, example)))

        assertEquals(
            listOf(LearnedWord("pick up", pickUp.sentence), LearnedWord("example", example.sentence)),
            contentOf(viewModel).learnedLast,
        )
    }

    @Test
    fun `a first read still awaited draws the loading`() = runTest {
        val viewModel: MeViewModel = shown()

        assertEquals(1 to MeUiState.Loading, words.readCount to viewModel.state.value)
    }

    @Test
    fun `a failed first read is told`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)

        val viewModel: MeViewModel = shown()

        assertEquals(MeUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `the retry of a failed first read draws the loading, then the words`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: MeViewModel = shown()

        viewModel.onIntent(MeIntent.RetryTapped)
        runCurrent()
        val retried: MeUiState = viewModel.state.value
        words.answerWords(LearnerWordsResult.Read(learnedExample))
        runCurrent()

        assertEquals(MeUiState.Loading to learnedOnce, retried to countsOf(viewModel))
    }

    @Test
    fun `a failed first read is read again a minute later with no tap`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: MeViewModel = shown()
        words.answerWords(LearnerWordsResult.Read(learnedExample))

        advanceTimeBy(1.minutes + 1.seconds)
        runCurrent()

        assertEquals(learnedOnce, countsOf(viewModel))
    }

    @Test
    fun `a learner back on Me sees the words as they are now`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        viewModel.onIntent(MeIntent.ScreenHidden)
        words.answerWords(LearnerWordsResult.Read(wordsOf(example, pickUp, learnedLast = listOf(pickUp, example))))

        viewModel.onIntent(MeIntent.ScreenShown)
        runCurrent()

        assertEquals(mapOf(WordGroup.Learned to 2), countsOf(viewModel))
        assertEquals(listOf("pick up", "example"), contentOf(viewModel).learnedLast.map(LearnedWord::word))
    }

    @Test
    fun `a learner back on Me keeps the counts and no word while the words are read again`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        viewModel.onIntent(MeIntent.ScreenHidden)

        viewModel.onIntent(MeIntent.ScreenShown)
        runCurrent()

        assertEquals(2, words.readCount)
        assertEquals(
            learnedExample.toMe().copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Answered),
            viewModel.state.value,
        )
    }

    @Test
    fun `a later read that fails keeps the counts and names no word of the answer before it`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        viewModel.onIntent(MeIntent.ScreenHidden)
        words.answerWords(LearnerWordsResult.Unreachable)

        viewModel.onIntent(MeIntent.ScreenShown)
        runCurrent()

        assertEquals(learnedOnce, countsOf(viewModel))
        assertEquals(emptyList<LearnedWord>(), contentOf(viewModel).learnedLast)
    }

    @Test
    fun `a hidden Me reads nothing`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: MeViewModel = shown()

        viewModel.onIntent(MeIntent.ScreenHidden)
        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(1, words.readCount)
    }

    @Test
    fun `Me shown 8 hours after its read names no word that the bound now keeps back`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        words.answerWords(LearnerWordsResult.Read(exampleKept))

        advanceTimeBy(8.hours)
        runCurrent()

        assertEquals(emptyList<LearnedWord>(), contentOf(viewModel).learnedLast)
    }

    @Test
    fun `a read again that fails is told beside the counts, which name no word`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        words.answerWords(LearnerWordsResult.Unreachable)

        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(
            learnedExample.toMe().copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Failed),
            viewModel.state.value,
        )
    }

    @Test
    fun `a tap on try again reads the words at once`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        words.answerWords(LearnerWordsResult.Unreachable)
        advanceTimeBy(1.hours)
        runCurrent()
        words.answerWords(LearnerWordsResult.Read(learnedExample))

        viewModel.onIntent(MeIntent.RetryTapped)
        runCurrent()

        assertEquals(learnedExample.toMe(), viewModel.state.value)
    }

    @Test
    fun `Me says it is reading from Try again until the answer, and keeps its counts`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        words.answerWords(LearnerWordsResult.Unreachable)
        advanceTimeBy(1.hours)
        runCurrent()

        viewModel.onIntent(MeIntent.RetryTapped)
        val whileReading: MeUiState = viewModel.state.value
        words.answerWords(LearnerWordsResult.Read(learnedExample))
        runCurrent()

        val named: MeUiState.Content = learnedExample.toMe()
        val reading: MeUiState = named.copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Reading)
        assertEquals(reading to named, whileReading to viewModel.state.value)
    }

    @Test
    fun `a try again that fails too is told beside the counts`() = runTest {
        val viewModel: MeViewModel = reading(learnedExample)
        words.answerWords(LearnerWordsResult.Unreachable)
        advanceTimeBy(1.hours)
        runCurrent()

        viewModel.onIntent(MeIntent.RetryTapped)
        words.answerWords(LearnerWordsResult.Unreachable)
        runCurrent()

        assertEquals(
            learnedExample.toMe().copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Failed),
            viewModel.state.value,
        )
    }

    @Test
    fun `Me left during Try again still says it is reading when it is shown again, until the answer`() = runTest {
        val viewModel: MeViewModel = leftDuringTryAgain()

        viewModel.onIntent(MeIntent.ScreenShown)
        runCurrent()
        val shownAgain: MeUiState = viewModel.state.value
        words.answerWords(LearnerWordsResult.Read(learnedExample))
        runCurrent()

        val named: MeUiState.Content = learnedExample.toMe()
        val reading: MeUiState = named.copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Reading)
        assertEquals(reading to named, shownAgain to viewModel.state.value)
    }

    @Test
    fun `a read that fails after the return is told beside the counts, with Try again`() = runTest {
        val viewModel: MeViewModel = leftDuringTryAgain()
        viewModel.onIntent(MeIntent.ScreenShown)
        runCurrent()

        words.answerWords(LearnerWordsResult.Unreachable)
        runCurrent()

        assertEquals(
            learnedExample.toMe().copy(learnedLast = emptyList(), lastRead = MeUiState.LastRead.Failed),
            viewModel.state.value,
        )
    }

    private val exampleKept: LearnerWords =
        wordsOf(keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 1))

    private val learnedExample: LearnerWords = wordsOf(example, learnedLast = listOf(example))

    private val learnedOnce: Map<WordGroup, Int> = mapOf(WordGroup.Learned to 1)

    private fun countsOf(viewModel: MeViewModel): Map<WordGroup, Int> =
        contentOf(viewModel).counts.associate { counted: MeUiState.WordCount -> counted.group to counted.count }

    private fun contentOf(viewModel: MeViewModel): MeUiState.Content = viewModel.state.value as MeUiState.Content

    private fun TestScope.leftDuringTryAgain(): MeViewModel {
        val viewModel: MeViewModel = reading(learnedExample)
        words.answerWords(LearnerWordsResult.Unreachable)
        advanceTimeBy(1.hours)
        runCurrent()
        viewModel.onIntent(MeIntent.RetryTapped)
        runCurrent()
        viewModel.onIntent(MeIntent.ScreenHidden)
        runCurrent()
        return viewModel
    }

    private fun TestScope.reading(read: LearnerWords): MeViewModel {
        words.answerWords(LearnerWordsResult.Read(read))
        return shown()
    }

    private fun TestScope.shown(): MeViewModel {
        val viewModel = MeViewModel(words, learner, TestClock(testScheduler, readInstant))
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
        viewModel.onIntent(MeIntent.ScreenShown)
        runCurrent()
        return viewModel
    }
}
