package com.emm.mygame

import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.navigation.TownFollowIntent
import com.emm.mygame.navigation.TownFollowViewModel
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class TownFollowViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val deviceStart: Instant = Instant.parse("2026-11-07T10:00:00Z")

    private val viewModel: TownFollowViewModel by lazy { TownFollowViewModel(towns, learner) }

    @Test
    fun `a task's answer reads a town sent after it`() = runTest {
        viewModel.onIntent(TownFollowIntent.TaskAnswered)
        runCurrent()

        assertEquals(1, towns.sentAfterNowCount)
    }

    @Test
    fun `reads the learner once when a door opens with no learner held`() = runTest {
        viewModel.onIntent(TownFollowIntent.ScreenShown(isLearnerReadOnOpen = true))
        viewModel.onIntent(TownFollowIntent.ScreenShown(isLearnerReadOnOpen = true))
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `sends no learner read when a door opens with a learner held`() = runTest {
        learner.hold(learnerOf(deviceStart))

        viewModel.onIntent(TownFollowIntent.ScreenShown(isLearnerReadOnOpen = true))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `leaves the learner read to a screen that reads the learner`() = runTest {
        viewModel.onIntent(TownFollowIntent.ScreenShown(isLearnerReadOnOpen = false))
        runCurrent()

        assertEquals(0, learner.readCount)
    }
}
