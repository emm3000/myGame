package com.emm.mygame.feature.today

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.testing.FakeKeepGoingRepository
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeReportRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TodayViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val towns: FakeTownRepository = FakeTownRepository()

    @Test
    fun `Today shows the learner's next step with no town`() = runTest {
        learner.answerRead(LearnerReadResult.Read(newLearner(lessonToStudy)))
        towns.answerRead(TownReadResult.NoTown)

        val viewModel: TodayViewModel = shown()

        assertEquals(
            TodayUiState.FirstCard.Study(firstLesson, number = 1),
            (viewModel.state.value as? TodayUiState.Content)?.first,
        )
    }

    @Test
    fun `the town rows hide when the player has no town`() = runTest {
        repeat(2) { learner.answerRead(LearnerReadResult.Read(newLearner())) }
        towns.answerRead(TownReadResult.Read(newTown(work = farmWorkLasting(2.minutes))))
        val viewModel: TodayViewModel = shown()
        towns.answerRead(TownReadResult.NoTown)

        viewModel.onIntent(TodayIntent.ScreenHidden)
        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()

        assertNull(contentOf(viewModel).town)
    }

    @Test
    fun `the first card is the reviews through the unread words first`() = runTest {
        val unreadFirst: LearnerNextStep = LearnerNextStep.Reviews(count = 4, readFirst = listOf(firstLesson))

        val viewModel: TodayViewModel = shownOn(newLearner(unreadFirst))

        assertEquals(TodayUiState.FirstCard.Reviews(count = 4, readFirst = firstLesson), contentOf(viewModel).first)
    }

    @Test
    fun `the eyebrow says Start here until the first lesson is studied`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))

        assertEquals(TodayUiState.Eyebrow.StartHere, contentOf(viewModel).eyebrow)
    }

    @Test
    fun `the eyebrow says What is next once the first lesson is studied`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(isFirstLessonStudied = true))

        assertEquals(TodayUiState.Eyebrow.WhatIsNext, contentOf(viewModel).eyebrow)
    }

    @Test
    fun `caught up shows the time of the next review`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(nextDueAt = readAt + 3.hours))

        assertEquals(nextReviewIn(3.hours, at = readAt + 3.hours), contentOf(viewModel).first)
    }

    @Test
    fun `the caught-up card's next review counts down`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(nextDueAt = readAt + 2.minutes))

        viewModel.state.test {
            assertEquals(2.minutes, nextReviewLeftOn(awaitItem()))
            assertEquals(1.minutes, nextReviewLeftOn(awaitItem()))
            assertEquals(59.seconds, nextReviewLeftOn(awaitItem()))
            assertEquals(58.seconds, nextReviewLeftOn(awaitItem()))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `on a device clock an hour behind, the next review counts down from the server's instant`() = runTest {
        val serverReadAt: Instant = readAt + 1.hours

        val viewModel: TodayViewModel =
            shownOn(newLearner(nextDueAt = serverReadAt + 3.hours, answeredAt = serverReadAt))

        assertEquals(nextReviewIn(3.hours, at = readAt + 3.hours), contentOf(viewModel).first)
    }

    @Test
    fun `Today rereads the learner once nextDueAt passes`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(nextDueAt = readAt + 3.minutes))
        learner.answerRead(LearnerReadResult.Read(twoReviewsDueAt(readAt + 3.minutes)))

        advanceTimeBy(2.minutes + 59.seconds)
        runCurrent()
        assertEquals(nextReviewIn(1.seconds, at = readAt + 3.minutes), contentOf(viewModel).first)
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(TodayUiState.FirstCard.Reviews(count = 2, readFirst = null), contentOf(viewModel).first)
    }

    @Test
    fun `Today keeps following after a reread at nextDueAt finds the api unreachable`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(nextDueAt = readAt + 3.minutes))
        learner.answerRead(LearnerReadResult.Unreachable)
        advanceTimeBy(3.minutes)
        runCurrent()
        learner.answerRead(LearnerReadResult.Read(twoReviewsDueAt(readAt + 4.minutes)))

        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(TodayUiState.FirstCard.Reviews(count = 2, readFirst = null), contentOf(viewModel).first)
    }

    @Test
    fun `a return to Today reads the learner again`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        learner.answerRead(LearnerReadResult.Read(twoReviewsDueAt(readAt)))

        viewModel.onIntent(TodayIntent.ScreenHidden)
        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()

        assertEquals(TodayUiState.FirstCard.Reviews(count = 2, readFirst = null), contentOf(viewModel).first)
    }

    @Test
    fun `an answer another screen read is drawn on return before Today's own read answers`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        viewModel.onIntent(TodayIntent.ScreenHidden)
        learner.hold(twoReviewsDueAt(readAt))

        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()

        assertEquals(TodayUiState.FirstCard.Reviews(count = 2, readFirst = null), contentOf(viewModel).first)
    }

    @Test
    fun `after an unreachable reread, the town is read at the next countdown before the retry is due`() = runTest {
        val jobBesideAWork: TownSnapshot =
            newTown(work = farmWorkLasting(3.minutes), job = jobOnTheWayLasting(3.minutes + 30.seconds))
        val viewModel: TodayViewModel = shownOn(town = jobBesideAWork)
        towns.answerRead(TownReadResult.Unreachable)
        advanceTimeBy(3.minutes)
        runCurrent()
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(29.seconds, contentOf(viewModel).town?.job?.remaining)
        towns.answerRead(TownReadResult.Read(newTown()))

        advanceTimeBy(29.seconds)
        runCurrent()

        assertNull(contentOf(viewModel).town?.job)
    }

    @Test
    fun `a building work's row in In progress repaints each minute, then each second in its last minute`() = runTest {
        val viewModel: TodayViewModel = shownOn(town = newTown(work = farmWorkLasting(2.minutes)))

        viewModel.state.test {
            assertEquals(farmWorkLeft(2.minutes), contentOf(awaitItem()).town?.work)
            assertEquals(farmWorkLeft(1.minutes), contentOf(awaitItem()).town?.work)
            assertEquals(farmWorkLeft(59.seconds), contentOf(awaitItem()).town?.work)
            assertEquals(farmWorkLeft(58.seconds), contentOf(awaitItem()).town?.work)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the job out's row in In progress counts down to its next phase, each second in its last minute`() = runTest {
        val viewModel: TodayViewModel = shownOn(town = newTown(job = jobOnTheWayLasting(2.minutes)))

        viewModel.state.test {
            assertEquals(outboundJobLeft(2.minutes), contentOf(awaitItem()).town?.job)
            assertEquals(outboundJobLeft(1.minutes), contentOf(awaitItem()).town?.job)
            assertEquals(outboundJobLeft(59.seconds), contentOf(awaitItem()).town?.job)
            assertEquals(outboundJobLeft(58.seconds), contentOf(awaitItem()).town?.job)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `beside a longer job, the work's row repaints each second in its last minute`() = runTest {
        val viewModel: TodayViewModel = shownOn(town = workBesideALongerJob())

        viewModel.state.test {
            assertEquals(farmWorkLeft(2.minutes), contentOf(awaitItem()).town?.work)
            assertEquals(farmWorkLeft(1.minutes), contentOf(awaitItem()).town?.work)
            assertEquals(farmWorkLeft(59.seconds), contentOf(awaitItem()).town?.work)
            assertEquals(farmWorkLeft(58.seconds), contentOf(awaitItem()).town?.work)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `beside a longer job, the town is read again at the work's finish`() = runTest {
        val viewModel: TodayViewModel = shownOn(town = workBesideALongerJob())
        towns.answerRead(TownReadResult.Read(newTown(job = jobOnTheWayLasting(10.minutes))))

        advanceTimeBy(2.minutes)
        runCurrent()

        assertNull(contentOf(viewModel).town?.work)
    }

    @Test
    fun `studying the lesson asks the learner's api to start it for a player with no town`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy), town = null)

        viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(listOf(firstLesson), learner.lessonStarts)
    }

    @Test
    fun `a started lesson leaves its words to read on the first card`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        val started: LearnerNextStep = LearnerNextStep.Reviews(count = 5, readFirst = listOf(firstLesson))
        learner.answerStart(LessonStartResult.Started(newLearner(started)))

        viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(TodayUiState.FirstCard.Reviews(count = 5, readFirst = firstLesson), contentOf(viewModel).first)
    }

    @Test
    fun `a started lesson opens its words once, however often Study was tapped`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))

        viewModel.effects.test {
            viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
            viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
            learner.answerStart(LessonStartResult.Started(newLearner()))
            runCurrent()

            assertEquals(TodayEffect.LessonStarted(firstLesson), awaitItem())
            expectNoEvents()
        }
        assertEquals(listOf(firstLesson), learner.lessonStarts)
    }

    @Test
    fun `a start the learner left Today during opens nothing, even answered after their return`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
        viewModel.onIntent(TodayIntent.ScreenHidden)
        viewModel.onIntent(TodayIntent.ScreenLeft)
        viewModel.onIntent(TodayIntent.ScreenShown)

        learner.answerStart(LessonStartResult.Started(newLearner()))
        runCurrent()

        viewModel.effects.test { expectNoEvents() }
    }

    @Test
    fun `a start that was not made opens nothing`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        val notStarted: List<LessonStartResult> = listOf(
            LessonStartResult.LessonNotFound,
            LessonStartResult.LessonAlreadyStudied,
            LessonStartResult.Unreachable,
        )

        viewModel.effects.test {
            notStarted.forEach { answer: LessonStartResult ->
                learner.answerStart(answer)
                viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
                runCurrent()
            }

            expectNoEvents()
        }
        assertEquals(notStarted.size, learner.lessonStarts.size)
    }

    @Test
    fun `an unreachable start stays on the first card`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        learner.answerStart(LessonStartResult.Unreachable)

        viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(TodayUiState.LessonStart.Unreachable, contentOf(viewModel).start)
        assertEquals(TodayUiState.FirstCard.Study(firstLesson, number = 1), contentOf(viewModel).first)
    }

    @Test
    fun `a refused start stays on the first card`() = runTest {
        val viewModel: TodayViewModel = shownOn(newLearner(lessonToStudy))
        learner.answerStart(LessonStartResult.LessonAlreadyStudied)

        viewModel.onIntent(TodayIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(TodayUiState.LessonStart.LessonAlreadyStudied, contentOf(viewModel).start)
    }

    @Test
    fun `an unreachable learner read with none held shows the error`() = runTest {
        val viewModel: TodayViewModel = shownOnUnreachable()

        assertEquals(TodayUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `retrying after the error reads the learner again`() = runTest {
        val viewModel: TodayViewModel = shownOnUnreachable()
        learner.answerRead(LearnerReadResult.Read(newLearner(lessonToStudy)))

        viewModel.onIntent(TodayIntent.RetryTapped)
        runCurrent()

        assertEquals(TodayUiState.FirstCard.Study(firstLesson, number = 1), contentOf(viewModel).first)
    }

    @Test
    fun `the first card is drawn while the town has not answered`() = runTest {
        learner.answerRead(LearnerReadResult.Read(newLearner(lessonToStudy)))

        val viewModel: TodayViewModel = shown()

        assertEquals(TodayUiState.FirstCard.Study(firstLesson, number = 1), contentOf(viewModel).first)
    }

    @Test
    fun `a town the first read could not reach joins Today at the retry`() = runTest {
        learner.answerRead(LearnerReadResult.Read(newLearner()))
        towns.answerRead(TownReadResult.Unreachable)
        val viewModel: TodayViewModel = shown()
        towns.answerRead(TownReadResult.Read(newTown(work = farmWorkLasting(5.minutes))))

        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(TownBuildingKind.Farm, contentOf(viewModel).town?.work?.building)
    }

    private fun TestScope.shown(): TodayViewModel {
        val viewModel: TodayViewModel =
            todayViewModelOf(learner, towns, FakeReportRepository(), FakeKeepGoingRepository())
        stopsWithTheTest(viewModel)
        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()
        return viewModel
    }

    private fun TestScope.shownOn(
        read: LearnerSnapshot = newLearner(),
        town: TownSnapshot? = newTown(),
    ): TodayViewModel {
        learner.answerRead(LearnerReadResult.Read(read))
        towns.answerRead(if (town == null) TownReadResult.NoTown else TownReadResult.Read(town))
        return shown()
    }

    private fun TestScope.shownOnUnreachable(): TodayViewModel {
        learner.answerRead(LearnerReadResult.Unreachable)
        towns.answerRead(TownReadResult.Unreachable)
        return shown()
    }

    private fun TestScope.stopsWithTheTest(viewModel: TodayViewModel) {
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                viewModel.onIntent(TodayIntent.ScreenHidden)
            }
        }
    }

    private fun contentOf(
        viewModel: TodayViewModel,
    ): TodayUiState.Content = contentOf(viewModel.state.value)

    private fun contentOf(state: TodayUiState): TodayUiState.Content = state as TodayUiState.Content

    private fun nextReviewLeftOn(state: TodayUiState): Duration? =
        (contentOf(state).first as? TodayUiState.FirstCard.CaughtUp)?.nextReview?.remaining

    private fun farmWorkLeft(remaining: Duration): TodayUiState.RunningWork = TodayUiState.RunningWork(
        building = TownBuildingKind.Farm,
        level = 2,
        remaining = remaining,
        finishesAt = readAt + 2.minutes,
    )

    private fun outboundJobLeft(remaining: Duration): TodayUiState.JobOut = TodayUiState.JobOut(
        phase = TownSnapshot.JobPhase.Outbound,
        remaining = remaining,
        finishesAt = readAt + 2.minutes,
    )

    private fun workBesideALongerJob(): TownSnapshot =
        newTown(work = farmWorkLasting(2.minutes), job = jobOnTheWayLasting(10.minutes))

    private fun twoReviewsDueAt(answeredAt: Instant): LearnerSnapshot =
        newLearner(LearnerNextStep.Reviews(count = 2, readFirst = emptyList()), answeredAt = answeredAt)

    private fun nextReviewIn(remaining: Duration, at: Instant): TodayUiState.FirstCard =
        TodayUiState.FirstCard.CaughtUp(TodayUiState.TimeAt(remaining, at))

    private companion object {
        val firstLesson: LessonId = LessonId("lesson-1")
        val lessonToStudy: LearnerNextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null)
    }
}
