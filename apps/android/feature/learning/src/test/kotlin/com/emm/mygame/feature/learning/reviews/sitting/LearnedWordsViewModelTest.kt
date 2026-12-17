package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.learnerReading
import com.emm.mygame.feature.learning.reviews.lessonOf
import com.emm.mygame.feature.learning.reviews.nothingDueUntil
import com.emm.mygame.feature.learning.reviews.openReview
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LearnedWordsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val homeHeld: LearnerReadResult = standingsOf(home = WordStanding.Hold, coffee = WordStanding.Hold)

    private val homeLearned: LearnerReadResult = standingsOf(home = WordStanding.Retained, coffee = WordStanding.Hold)

    private fun standingsOf(home: WordStanding, coffee: WordStanding): LearnerReadResult =
        learnerReading(lessonOf("lesson-1", listOf(home)), lessonOf("lesson-2", listOf(coffee)))

    private fun TestScope.endedOnHomeHad(): ReviewViewModel {
        learning.answerRead(dueNow(homeRecall))
        val viewModel: ReviewViewModel = openReview(learning, learner = learner, words = words)
        answer(learning, viewModel, hadHome, reread = nothingDueUntil(firstReadAt + 9.minutes))
        return viewModel
    }

    private fun ReviewViewModel.learned(): List<String> =
        end().sitting?.learned.orEmpty().map(ReviewUiState.LearnedWord::word)

    @Test
    fun `a word whose standing became retained in the sitting is an achievement`() = runTest {
        learner.answerRead(homeHeld)
        learner.answerRead(homeLearned)

        assertEquals(listOf("home"), endedOnHomeHad().learned())
    }

    @Test
    fun `a word already retained when the sitting opened is no achievement`() = runTest {
        repeat(OPENED_AND_ENDED) { learner.answerRead(homeLearned) }

        assertEquals(emptyList<String>(), endedOnHomeHad().learned())
    }

    @Test
    fun `a word that became retained with no answer in this sitting is no achievement`() = runTest {
        learner.answerRead(homeHeld)
        learner.answerRead(standingsOf(home = WordStanding.Retained, coffee = WordStanding.Retained))

        assertEquals(listOf("home"), endedOnHomeHad().learned())
    }

    @Test
    fun `no word is called learned while the learner read after the sitting is on its way`() = runTest {
        learner.answerRead(homeHeld)
        val viewModel: ReviewViewModel = endedOnHomeHad()
        val before: List<String> = viewModel.learned()

        learner.answerRead(homeLearned)
        runCurrent()

        assertEquals(emptyList<String>() to listOf("home"), before to viewModel.learned())
    }

    @Test
    fun `no word is called learned when the learner read after the sitting fails`() = runTest {
        learner.answerRead(homeHeld)
        learner.answerRead(LearnerReadResult.Unreachable)

        assertEquals(emptyList<String>(), endedOnHomeHad().learned())
    }

    @Test
    fun `with no standing known before the sitting, no word is called learned`() = runTest {
        val viewModel: ReviewViewModel = endedOnHomeHad()
        learner.answerRead(homeLearned)
        runCurrent()

        assertEquals(emptyList<String>(), viewModel.learned())
    }

    @Test
    fun `the learner already held when the sitting opens stands in for a slow read`() = runTest {
        learner.hold((homeHeld as LearnerReadResult.Read).learner)
        val viewModel: ReviewViewModel = endedOnHomeHad()
        learner.answerRead(homeLearned)
        runCurrent()

        assertEquals(listOf("home"), viewModel.learned())
    }

    @Test
    fun `the learner read as the sitting opens counts over an older one held`() = runTest {
        learner.hold((homeHeld as LearnerReadResult.Read).learner)
        repeat(OPENED_AND_ENDED) { learner.answerRead(homeLearned) }

        assertEquals(emptyList<String>(), endedOnHomeHad().learned())
    }

    @Test
    fun `a word learned in one sitting is not learned again in the next`() = runTest {
        learner.answerRead(homeHeld)
        learner.answerRead(homeLearned)
        val viewModel: ReviewViewModel = endedOnHomeHad()
        learning.answerRead(dueNow(homeRecall))
        advanceTimeBy(9.minutes + 1.seconds)
        learning.answerRead(dueNow(homeRecall))

        viewModel.onIntent(ReviewIntent.StartTapped)
        answer(learning, viewModel, hadHome, reread = nothingDueUntil(firstReadAt + 30.minutes))
        learner.answerRead(homeLearned)
        runCurrent()

        assertEquals(emptyList<String>(), viewModel.learned())
    }

    @Test
    fun `a learned word is shown in the sentence that GET words sends`() = runTest {
        learner.answerRead(homeHeld)
        learner.answerRead(homeLearned)
        words.answerWords(wordsSent(sentHome))

        assertEquals(
            listOf(ReviewUiState.LearnedWord(word = "home", sentence = sentHome.sentence)),
            endedOnHomeHad().end().sitting?.learned,
        )
    }

    @Test
    fun `a learned word that GET words does not send has no sentence`() = runTest {
        learner.answerRead(homeHeld)
        learner.answerRead(homeLearned)
        words.answerWords(wordsSent(sentWordOf(coffeeRecall, "coffee", meaning = "café", sentence = "Hot coffee.")))

        assertEquals(
            listOf(ReviewUiState.LearnedWord(word = "home", sentence = null)),
            endedOnHomeHad().end().sitting?.learned,
        )
    }

    private companion object {
        const val OPENED_AND_ENDED: Int = 2
    }
}
