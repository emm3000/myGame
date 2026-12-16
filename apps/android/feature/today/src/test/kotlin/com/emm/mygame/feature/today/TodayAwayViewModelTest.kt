package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.report.ReportReadResult
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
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
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TodayAwayViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val reports: FakeReportRepository = FakeReportRepository()

    @Test
    fun `a read that answers away draws what the town gained`() = runTest {
        val viewModel: TodayViewModel = shownOn(newTown(away = TownSnapshot.Away(gains)))

        assertEquals(gains, gainedOn(viewModel))
    }

    @Test
    fun `a read that answers no away draws no gains`() = runTest {
        val viewModel: TodayViewModel = shownOn(newTown(away = null))

        assertEquals(emptyList<TownSnapshot.Cost>(), gainedOn(viewModel))
    }

    @Test
    fun `keeps the gains while a later read on Today answers no away`() = runTest {
        val farmWork: TownSnapshot.WorkItem = farmWorkLasting(1.minutes)
        val viewModel: TodayViewModel =
            shownOn(newTown(work = farmWork, away = TownSnapshot.Away(gains)))
        towns.answerRead(TownReadResult.Read(newTown(away = null)))

        advanceTimeBy(61.seconds)
        runCurrent()

        assertEquals(gains, gainedOn(viewModel))
    }

    @Test
    fun `drops the gains once the player leaves Today`() = runTest {
        val viewModel: TodayViewModel = shownOn(newTown(away = TownSnapshot.Away(gains)))
        towns.answerRead(TownReadResult.Read(newTown(away = null)))
        reports.answerRead(ReportReadResult.Read(noNews))

        viewModel.onIntent(TodayIntent.ScreenHidden)
        viewModel.onIntent(TodayIntent.ScreenLeft)
        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()

        assertEquals(emptyList<TownSnapshot.Cost>(), gainedOn(viewModel))
    }

    @Test
    fun `keeps drawing the gains while Today gives way to another screen`() = runTest {
        val viewModel: TodayViewModel = shownOn(newTown(away = TownSnapshot.Away(gains)))

        viewModel.onIntent(TodayIntent.ScreenLeft)

        assertEquals(gains, gainedOn(viewModel))
    }

    @Test
    fun `keeps the gains while Today stops and starts again with no navigation between`() = runTest {
        val viewModel: TodayViewModel = shownOn(newTown(away = TownSnapshot.Away(gains)))
        towns.answerRead(TownReadResult.Read(newTown(away = null)))
        reports.answerRead(ReportReadResult.Read(noNews))

        viewModel.onIntent(TodayIntent.ScreenHidden)
        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()

        assertEquals(gains, gainedOn(viewModel))
    }

    private fun TestScope.shownOn(town: TownSnapshot): TodayViewModel {
        learner.answerRead(LearnerReadResult.Read(newLearner()))
        towns.answerRead(TownReadResult.Read(town))
        reports.answerRead(ReportReadResult.Read(noNews))
        val viewModel: TodayViewModel = todayViewModelOf(learner, towns, reports, FakeKeepGoingRepository())
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                viewModel.onIntent(TodayIntent.ScreenHidden)
            }
        }
        viewModel.onIntent(TodayIntent.ScreenShown)
        runCurrent()
        return viewModel
    }

    private fun gainedOn(viewModel: TodayViewModel): List<TownSnapshot.Cost>? =
        (viewModel.state.value as TodayUiState.Content).town?.gained

    private companion object {
        val gains: List<TownSnapshot.Cost> = listOf(
            TownSnapshot.Cost(TownResourceKind.Money, 120),
            TownSnapshot.Cost(TownResourceKind.Food, 45),
        )
        val noNews: TownReport =
            TownReport(dueCount = 0, readFirst = emptyList(), nextDueAt = null, news = emptyList(), readAt = readAt)
    }
}
