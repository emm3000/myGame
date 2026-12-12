package com.emm.mygame.feature.shell.ring

import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.shell.learnerOf
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RetainedWordsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val firstReadAt: Instant = Instant.parse("2026-11-07T10:00:00Z")

    @Test
    fun `plays nothing on the first read`() = runTest {
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 2, total = 5)))

        val viewModel: RetainedWordsViewModel = shownViewModel()

        assertEquals(RetainedWordsUiState.Shown(count = 2, total = 5, countBefore = 2), viewModel.state.value)
    }

    @Test
    fun `moves the ring when a word is retained`() = runTest {
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 1, total = 5)))
        val viewModel: RetainedWordsViewModel = shownViewModel()

        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 2, total = 5), readAt = firstReadAt + 1.minutes))

        assertEquals(RetainedWordsUiState.Shown(count = 2, total = 5, countBefore = 1), viewModel.state.value)
    }

    @Test
    fun `plays nothing when two reads agree`() = runTest {
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 1, total = 5)))
        val viewModel: RetainedWordsViewModel = shownViewModel()
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 2, total = 5), readAt = firstReadAt + 1.minutes))

        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 2, total = 5), readAt = firstReadAt + 2.minutes))

        assertEquals(RetainedWordsUiState.Shown(count = 2, total = 5, countBefore = 2), viewModel.state.value)
    }

    @Test
    fun `plays nothing when the ring counts another lesson`() = runTest {
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 4, total = 5)))
        val viewModel: RetainedWordsViewModel = shownViewModel()

        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 5, total = 6), readAt = firstReadAt + 1.minutes))

        assertEquals(RetainedWordsUiState.Shown(count = 5, total = 6, countBefore = 5), viewModel.state.value)
    }

    @Test
    fun `plays nothing when a retained word falls back`() = runTest {
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 2, total = 5)))
        val viewModel: RetainedWordsViewModel = shownViewModel()

        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 1, total = 5), readAt = firstReadAt + 1.minutes))

        assertEquals(RetainedWordsUiState.Shown(count = 1, total = 5, countBefore = 1), viewModel.state.value)
    }

    @Test
    fun `plays nothing when the read before held no words`() = runTest {
        heldRead(learnerWith(retained = null))
        val viewModel: RetainedWordsViewModel = shownViewModel()

        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 1, total = 5), readAt = firstReadAt + 1.minutes))

        assertEquals(RetainedWordsUiState.Shown(count = 1, total = 5, countBefore = 1), viewModel.state.value)
    }

    @Test
    fun `hides the ring when a read holds no words`() = runTest {
        heldRead(learnerWith(LearnerSnapshot.RetainedWords(count = 1, total = 5)))
        val viewModel: RetainedWordsViewModel = shownViewModel()

        heldRead(learnerWith(retained = null, readAt = firstReadAt + 1.minutes))

        assertEquals(RetainedWordsUiState.Hidden, viewModel.state.value)
    }

    private fun TestScope.heldRead(read: LearnerSnapshot) {
        learner.answerRead(LearnerReadResult.Read(read))
        backgroundScope.launch { learner.read() }
        runCurrent()
    }

    private fun TestScope.shownViewModel(): RetainedWordsViewModel {
        val viewModel: RetainedWordsViewModel = RetainedWordsViewModel(learner, doesScreenReadLearner = true)
        runCurrent()
        return viewModel
    }

    private fun learnerWith(retained: LearnerSnapshot.RetainedWords?, readAt: Instant = firstReadAt): LearnerSnapshot =
        learnerOf(readAt, retainedWords = retained)
}
