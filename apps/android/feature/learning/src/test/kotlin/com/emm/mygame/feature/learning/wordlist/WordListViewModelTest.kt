package com.emm.mygame.feature.learning.wordlist

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.feature.learning.me.MeUiState
import com.emm.mygame.feature.learning.me.toMe
import com.emm.mygame.feature.learning.me.wordIn
import com.emm.mygame.feature.learning.me.wordsOf
import com.emm.mygame.feature.learning.tab.learnerOf
import com.emm.mygame.feature.learning.tab.readInstant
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
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class WordListViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val caughtUp: LearnerNextStep = LearnerNextStep.CaughtUp(text = null)

    private val missedOften: LearnerWords.Word = wordIn(WordStanding.Recognize, "deadline", "We'll miss the ", ".")

    private val read: LearnerWords.Word = wordIn(WordStanding.Recall, "bug", "Sorry, there's a ", ".")

    private val named: LearnerWords.Word = wordIn(WordStanding.Hold, "email", "I'll send you an ", ".")

    private val learned: LearnerWords.Word = wordIn(WordStanding.Retained, "example", "Can you give me an ", "?")

    private val oneOfEach: LearnerWords = wordsOf(
        wordIn(WordStanding.NotStarted),
        missedOften,
        read,
        named,
        learned,
        toWorkOn = listOf(missedOften),
    )

    @Test
    fun `each list shows the words of its standing and no other`() = runTest {
        val listed: Map<WordGroup, List<String>> = WordGroup.entries.associateWith { group: WordGroup ->
            wordsShown(reading(oneOfEach, group))
        }

        assertEquals(
            mapOf(
                WordGroup.ToWorkOn to listOf("deadline"),
                WordGroup.CanRead to listOf("bug"),
                WordGroup.CanName to listOf("email"),
                WordGroup.Learned to listOf("example"),
            ),
            listed,
        )
    }

    @Test
    fun `Words to work on keeps the server's order`() = runTest {
        val sent: LearnerWords = wordsOf(read, named, learned, toWorkOn = listOf(named, learned, read))

        val viewModel: WordListViewModel = reading(sent, WordGroup.ToWorkOn)

        assertEquals(listOf("email", "example", "bug"), wordsShown(viewModel))
    }

    @Test
    fun `Me's count equals the list's count plus its kept count, in every group`() = runTest {
        val sent: LearnerWords = wordsOf(
            missedOften,
            read,
            named,
            learned,
            toWorkOn = listOf(missedOften, read),
            toWorkOnKeptCount = 5,
            keptCounts = LearnerWords.KeptCounts(recall = 2, hold = 3, retained = 4),
        )

        val inTheLists: Map<WordGroup, Int> = WordGroup.entries.associateWith { group: WordGroup ->
            val list: WordListUiState.Content = contentOf(reading(sent, group))
            list.words.size + list.keptCount
        }
        val onMe: Map<WordGroup, Int> =
            sent.toMe().counts.associate { counted: MeUiState.WordCount -> counted.group to counted.count }

        val countOfEach: Map<WordGroup, Int> =
            mapOf(WordGroup.ToWorkOn to 7, WordGroup.CanRead to 3, WordGroup.CanName to 4, WordGroup.Learned to 5)
        assertEquals(countOfEach to countOfEach, onMe to inTheLists)
    }

    @Test
    fun `a list whose every word is kept holds no word and the count kept`() = runTest {
        val sent: LearnerWords = wordsOf(toWorkOnKeptCount = 3)

        val viewModel: WordListViewModel = reading(sent, WordGroup.ToWorkOn)

        assertEquals(emptyList<String>() to 3, wordsShown(viewModel) to contentOf(viewModel).keptCount)
    }

    @Test
    fun `nothing sounds before a tap`() = runTest {
        reading(oneOfEach, WordGroup.Learned)

        assertEquals(emptyList<List<String>>(), voice.said)
    }

    @Test
    fun `Listen says the sentence at a tap`() = runTest {
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.Learned)

        viewModel.onIntent(WordListIntent.ListenTapped(learned.id))
        runCurrent()

        assertEquals(listOf(listOf("Can you give me an example?")), voice.said)
    }

    @Test
    fun `the row being said is drawn as sounding`() = runTest {
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.Learned)

        viewModel.onIntent(WordListIntent.ListenTapped(learned.id))
        voice.startSounding()
        runCurrent()

        assertEquals(learned.id, contentOf(viewModel).listen.sounding)
    }

    @Test
    fun `a second tap stops the voice`() = runTest {
        val viewModel: WordListViewModel = sayingTheLearnedSentence()

        viewModel.onIntent(WordListIntent.ListenTapped(learned.id))
        runCurrent()

        assertEquals(false to 1, voice.isSpeaking to voice.said.size)
    }

    @Test
    fun `a tap on another row says that row's sentence`() = runTest {
        val real: LearnerWords.Word = wordIn(WordStanding.Recall, "real", "Wait, is the bug ", "?")
        val viewModel: WordListViewModel = reading(wordsOf(read, real), WordGroup.CanRead)
        viewModel.onIntent(WordListIntent.ListenTapped(read.id))
        voice.startSounding()
        runCurrent()

        viewModel.onIntent(WordListIntent.ListenTapped(real.id))
        voice.startSounding()
        runCurrent()

        assertEquals(listOf(listOf("Sorry, there's a bug."), listOf("Wait, is the bug real?")), voice.said)
        assertEquals(real.id, contentOf(viewModel).listen.sounding)
    }

    @Test
    fun `leaving the list stops the voice`() = runTest {
        val viewModel: WordListViewModel = sayingTheLearnedSentence()

        viewModel.onIntent(WordListIntent.ScreenHidden)
        runCurrent()

        assertEquals(false, voice.isSpeaking)
    }

    @Test
    fun `the words are read again when the list is shown again`() = runTest {
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.Learned)
        viewModel.onIntent(WordListIntent.ScreenHidden)
        words.answerWords(LearnerWordsResult.Read(wordsOf(learned, wordIn(WordStanding.Retained, "pick up"))))

        viewModel.onIntent(WordListIntent.ScreenShown)
        runCurrent()

        assertEquals(2 to listOf("example", "pick up"), words.readCount to wordsShown(viewModel))
    }

    @Test
    fun `a hidden list holds no word of its answer`() = runTest {
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.Learned)

        viewModel.onIntent(WordListIntent.ScreenHidden)
        runCurrent()

        assertEquals(WordListUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `a failed read on the way back names no word of the answer before it`() = runTest {
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.Learned)
        viewModel.onIntent(WordListIntent.ScreenHidden)
        words.answerWords(LearnerWordsResult.Unreachable)

        viewModel.onIntent(WordListIntent.ScreenShown)
        runCurrent()

        assertEquals(WordListUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `the retry of a failed read draws the words`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: WordListViewModel = shown(WordGroup.Learned)

        viewModel.onIntent(WordListIntent.RetryTapped)
        words.answerWords(LearnerWordsResult.Read(oneOfEach))
        runCurrent()

        assertEquals(listOf("example"), wordsShown(viewModel))
    }

    @Test
    fun `an open list reads the words again at the learner's next due instant`() = runTest {
        learner.hold(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        reading(oneOfEach, WordGroup.ToWorkOn)

        advanceTimeBy(5.minutes)
        val readBeforeDue: Int = words.readCount
        runCurrent()

        assertEquals(1 to 2, readBeforeDue to words.readCount)
    }

    @Test
    fun `a word to work on that came due is no longer drawn`() = runTest {
        learner.hold(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.ToWorkOn)
        words.answerWords(LearnerWordsResult.Read(wordsOf(read, named, learned, toWorkOnKeptCount = 1)))

        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(emptyList<String>() to 1, wordsShown(viewModel) to contentOf(viewModel).keptCount)
    }

    @Test
    fun `an open list reads the words again when the learner is read again`() = runTest {
        learner.hold(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        reading(oneOfEach, WordGroup.ToWorkOn)

        learner.hold(learnerOf(caughtUp, nextDueAt = readInstant + 9.minutes))
        runCurrent()

        assertEquals(2, words.readCount)
    }

    @Test
    fun `on a phone whose clock runs ahead, the words are read at the server's next due instant`() = runTest {
        words.answerWords(LearnerWordsResult.Read(oneOfEach))
        shown(WordGroup.ToWorkOn, phoneStart = readInstant + 10.minutes)
        words.answerWords(LearnerWordsResult.Read(oneOfEach))
        learner.hold(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))

        advanceTimeBy(5.minutes)
        val readBeforeDue: Int = words.readCount
        runCurrent()

        assertEquals(2 to 3, readBeforeDue to words.readCount)
    }

    @Test
    fun `a read again that fails says so and draws no word that may have come due`() = runTest {
        learner.hold(learnerOf(caughtUp, nextDueAt = readInstant + 5.minutes))
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.ToWorkOn)
        words.answerWords(LearnerWordsResult.Unreachable)

        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(WordListUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `a read again that keeps the word being said stops the voice`() = runTest {
        sayingTheLearnedSentence()
        words.answerWords(LearnerWordsResult.Read(wordsOf(read)))

        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(false, voice.isSpeaking)
    }

    @Test
    fun `a read again that fails stops the voice`() = runTest {
        sayingTheLearnedSentence()
        words.answerWords(LearnerWordsResult.Unreachable)

        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(false, voice.isSpeaking)
    }

    @Test
    fun `a read again that still lists the word being said lets the voice go on`() = runTest {
        sayingTheLearnedSentence()
        words.answerWords(LearnerWordsResult.Read(oneOfEach))

        advanceTimeBy(1.hours)
        runCurrent()

        assertEquals(true, voice.isSpeaking)
    }

    private fun TestScope.sayingTheLearnedSentence(): WordListViewModel {
        val viewModel: WordListViewModel = reading(oneOfEach, WordGroup.Learned)
        viewModel.onIntent(WordListIntent.ListenTapped(learned.id))
        voice.startSounding()
        runCurrent()
        return viewModel
    }

    private fun wordsShown(viewModel: WordListViewModel): List<String> =
        contentOf(viewModel).words.map(WordListUiState.ListedWord::word)

    private fun contentOf(viewModel: WordListViewModel): WordListUiState.Content =
        viewModel.state.value as WordListUiState.Content

    private fun TestScope.reading(sent: LearnerWords, group: WordGroup): WordListViewModel {
        words.answerWords(LearnerWordsResult.Read(sent))
        return shown(group)
    }

    private fun TestScope.shown(group: WordGroup, phoneStart: Instant = readInstant): WordListViewModel {
        val viewModel = WordListViewModel(
            group = group,
            words = words,
            learner = learner,
            voice = voice,
            clock = TestClock(testScheduler, phoneStart),
        )
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                viewModel.viewModelScope.cancel()
            }
        }
        viewModel.onIntent(WordListIntent.ScreenShown)
        runCurrent()
        return viewModel
    }
}
