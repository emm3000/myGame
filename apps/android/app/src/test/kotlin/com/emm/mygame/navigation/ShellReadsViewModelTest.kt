package com.emm.mygame.navigation

import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.learnerOf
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

class ShellReadsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val deviceStart: Instant = Instant.parse("2026-11-07T10:00:00Z")

    private val dueInAMinute: LearnerSnapshot = learnerOf(deviceStart, nextDueAt = deviceStart + 1.minutes)

    private val noneAhead: LearnerSnapshot = learnerOf(deviceStart + 1.minutes)

    @Test
    fun `a task's answer reads a town sent after it`() = runTest {
        shellReads().onIntent(ShellReadsIntent.TaskAnswered)
        runCurrent()

        assertEquals(1, towns.sentAfterNowCount)
    }

    @Test
    fun `reads the learner once when a door opens with no learner held`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()

        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromOpen))
        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromOpen))
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `sends no learner read when a door opens with a learner held`() = runTest {
        learner.hold(learnerOf(deviceStart))

        shellReads().onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromOpen))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `leaves the learner read to a screen that reads the learner`() = runTest {
        shellReads().onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.None))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `reads the learner at the next due instant, not before it`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()
        learner.hold(dueInAMinute)
        learner.answerRead(LearnerReadResult.Read(noneAhead))
        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromNextDue))

        advanceTimeBy(1.minutes)
        val readsBeforeDue: Int = learner.readCount
        runCurrent()

        assertEquals(0 to 1, readsBeforeDue to learner.readCount)
    }

    @Test
    fun `reads the learner at the server's instant on a phone whose clock runs an hour ahead`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads(deviceNow = deviceStart + 1.hours)
        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromOpen))
        learner.answerRead(LearnerReadResult.Read(dueInAMinute))
        runCurrent()

        advanceTimeBy(1.minutes)
        val readsBeforeDue: Int = learner.readCount
        runCurrent()

        assertEquals(1 to 2, readsBeforeDue to learner.readCount)
    }

    @Test
    fun `reads no learner at the due instant once its screen is hidden`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()
        learner.hold(dueInAMinute)
        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromNextDue))

        viewModel.onIntent(ShellReadsIntent.ScreenHidden)
        advanceTimeBy(2.minutes)

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `reads the learner when a door comes back past the due instant`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()
        learner.hold(dueInAMinute)
        learner.answerRead(LearnerReadResult.Read(noneAhead))
        advanceTimeBy(2.minutes)

        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromOpen))
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `leaves a learner past the due instant to the ring that reads it on open`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()
        learner.hold(dueInAMinute)
        advanceTimeBy(2.minutes)

        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromNextDue))
        runCurrent()

        assertEquals(0, learner.readCount)
    }

    @Test
    fun `reads a learner past the due instant a minute after the ring's read on open is lost`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()
        learner.hold(dueInAMinute)
        learner.answerRead(LearnerReadResult.Read(noneAhead))
        advanceTimeBy(2.minutes)
        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromNextDue))

        advanceTimeBy(1.minutes)
        val readsBeforeRetry: Int = learner.readCount
        runCurrent()

        assertEquals(0 to 1, readsBeforeRetry to learner.readCount)
    }

    @Test
    fun `reads the learner again a minute after a read that could not reach the api`() = runTest {
        val viewModel: ShellReadsViewModel = shellReads()
        learner.hold(dueInAMinute)
        learner.answerRead(LearnerReadResult.Unreachable)
        learner.answerRead(LearnerReadResult.Read(noneAhead))
        viewModel.onIntent(ShellReadsIntent.ScreenShown(LearnerFollow.FromNextDue))
        advanceTimeBy(1.minutes + 1.seconds)
        val readsAtDue: Int = learner.readCount

        advanceTimeBy(1.minutes)

        assertEquals(1 to 2, readsAtDue to learner.readCount)
    }

    private fun TestScope.shellReads(deviceNow: Instant = deviceStart): ShellReadsViewModel =
        ShellReadsViewModel(towns, learner, TestClock(testScheduler, deviceNow))
}
