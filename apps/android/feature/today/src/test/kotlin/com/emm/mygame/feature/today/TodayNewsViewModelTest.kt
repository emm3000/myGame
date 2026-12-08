package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.report.ReportCloseResult
import com.emm.mygame.core.model.report.ReportReadResult
import com.emm.mygame.core.model.report.TownReport
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSite
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.guidance.NextStep
import com.emm.mygame.core.model.town.hiring.TownHireKind
import com.emm.mygame.core.model.town.news.TownNews
import com.emm.mygame.core.testing.FakeKeepGoingRepository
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TodayNewsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val reports: FakeReportRepository = FakeReportRepository()

    @Test
    fun `What happened draws the three newest events not yet closed`() = runTest {
        val viewModel: TodayViewModel = shownWith(listOf(farmBuilt, jobBack, hired, lessonStudied, becameCity))

        assertEquals(listOf(farmBuilt, jobBack, hired), whatHappenedOf(viewModel)?.events?.map { it.news })
    }

    @Test
    fun `What happened draws nothing while every event is closed`() = runTest {
        val viewModel: TodayViewModel = shownWith(emptyList())

        assertNull(whatHappenedOf(viewModel))
    }

    @Test
    fun `a building built, a lesson studied, a skill earned and a city are achievements`() {
        val achievements: List<TownNews> = listOf(farmBuilt, lessonStudied, skillEarned, becameCity)

        assertEquals(
            achievements.map { news: TownNews -> TodayUiState.NewsEvent.Achievement(news) },
            achievements.map(::newsEventOf),
        )
    }

    @Test
    fun `every other event is a plain row`() {
        val others: List<TownNews> = listOf(
            jobBack,
            hired,
            TownNews.BuildingWorkStopped(at, TownBuildingKind.Farm, level = 2, refund = emptyList()),
            TownNews.LessonStopped(at),
            TownNews.HiringStopped(at, TownHireKind.Truck, delivered = 1, stopped = 1, refund = emptyList()),
            TownNews.JobCalledBack(at, site, pay = emptyList()),
            TownNews.CleanUpDone(at, site, reward = emptyList()),
            TownNews.CleanUpFailed(at, site),
        )

        assertEquals(others.map { news: TownNews -> TodayUiState.NewsEvent.Plain(news) }, others.map(::newsEventOf))
    }

    @Test
    fun `Close sends the readAt of the Report drawn at the tap`() = runTest {
        val viewModel: TodayViewModel = shownWith(listOf(farmBuilt))

        viewModel.onIntent(TodayIntent.NewsCloseTapped)
        runCurrent()

        assertEquals(listOf(readAt), reports.closedReadAts)
    }

    @Test
    fun `a later read answered during the close leaves the readAt it sent as drawn at the tap`() = runTest {
        val viewModel: TodayViewModel = closingWith(listOf(farmBuilt))

        readAgain(viewModel, laterReport)
        reports.answerClose(ReportCloseResult.Closed)
        runCurrent()

        assertEquals(listOf(readAt), reports.closedReadAts)
    }

    @Test
    fun `an event read while the close is on its way is drawn alone once the close answers`() = runTest {
        val viewModel: TodayViewModel = closingWith(listOf(farmBuilt))

        readAgain(viewModel, laterReport)
        reports.answerClose(ReportCloseResult.Closed)
        runCurrent()

        assertEquals(
            TodayUiState.WhatHappened(listOf(TodayUiState.NewsEvent.Plain(laterHired)), readAt, idle),
            whatHappenedOf(viewModel),
        )
    }

    @Test
    fun `a read sent before the close draws only the later event when it answers after it`() = runTest {
        val viewModel: TodayViewModel = closingWith(listOf(farmBuilt))
        readAgain(viewModel)
        reports.answerClose(ReportCloseResult.Closed)
        runCurrent()

        reports.answerRead(laterReport)
        runCurrent()

        assertEquals(listOf(laterHired), whatHappenedOf(viewModel)?.events?.map { it.news })
    }

    @Test
    fun `a read sent before the close never brings the closed news back`() = runTest {
        val viewModel: TodayViewModel = closingWith(listOf(farmBuilt))
        readAgain(viewModel)
        reports.answerClose(ReportCloseResult.Closed)
        runCurrent()

        reports.answerRead(ReportReadResult.Read(reportOf(listOf(farmBuilt), laterReadAt)))
        runCurrent()

        assertNull(whatHappenedOf(viewModel))
    }

    @Test
    fun `Close after a failed close sends the readAt drawn at the new tap`() = runTest {
        val viewModel: TodayViewModel = closingWith(listOf(farmBuilt))
        readAgain(viewModel, laterReport)
        reports.answerClose(ReportCloseResult.Unreachable)
        runCurrent()

        viewModel.onIntent(TodayIntent.NewsCloseTapped)
        runCurrent()

        assertEquals(listOf(readAt, laterReadAt), reports.closedReadAts)
    }

    @Test
    fun `Close keeps waiting for its answer across a Report with no news`() = runTest {
        val viewModel: TodayViewModel = closingWith(listOf(farmBuilt))

        readAgain(viewModel, ReportReadResult.Read(reportOf(emptyList())))
        readAgain(viewModel, laterReport)

        assertEquals(TodayUiState.NewsClose.Waiting, whatHappenedOf(viewModel)?.close)
    }

    @Test
    fun `What happened goes once the news is closed`() = runTest {
        val viewModel: TodayViewModel = shownWith(listOf(farmBuilt))
        reports.answerClose(ReportCloseResult.Closed)

        viewModel.onIntent(TodayIntent.NewsCloseTapped)
        runCurrent()

        assertNull(whatHappenedOf(viewModel))
    }

    @Test
    fun `Close waits for the server's answer`() = runTest {
        val viewModel: TodayViewModel = shownWith(listOf(farmBuilt))

        viewModel.onIntent(TodayIntent.NewsCloseTapped)
        runCurrent()

        assertEquals(TodayUiState.NewsClose.Waiting, whatHappenedOf(viewModel)?.close)
    }

    @Test
    fun `a close the server never heard keeps the events beside its refusal`() = runTest {
        val viewModel: TodayViewModel = shownWith(listOf(farmBuilt))
        reports.answerClose(ReportCloseResult.Unreachable)

        viewModel.onIntent(TodayIntent.NewsCloseTapped)
        runCurrent()

        assertEquals(
            TodayUiState.WhatHappened(listOf(TodayUiState.NewsEvent.Achievement(farmBuilt)), readAt, unreachable),
            whatHappenedOf(viewModel),
        )
    }

    @Test
    fun `a finished countdown reads the news again`() = runTest {
        val running: TownSnapshot =
            newTown(nextStep = NextStep.LessonToStudy(firstLesson), work = farmWorkLasting(1.minutes))
        val viewModel: TodayViewModel = shownWith(emptyList(), town = running)
        towns.answerRead(TownReadResult.Read(newTown(nextStep = NextStep.LessonToStudy(firstLesson))))
        reports.answerRead(ReportReadResult.Read(reportOf(listOf(farmBuilt))))

        advanceTimeBy(61.seconds)
        runCurrent()

        assertEquals(listOf(farmBuilt), whatHappenedOf(viewModel)?.events?.map { it.news })
    }

    private fun TestScope.shownWith(
        news: List<TownNews>,
        town: TownSnapshot = newTown(nextStep = NextStep.LessonToStudy(firstLesson)),
    ): TodayViewModel {
        towns.answerRead(TownReadResult.Read(town))
        reports.answerRead(ReportReadResult.Read(reportOf(news)))
        val viewModel: TodayViewModel = todayViewModelOf(towns, reports, FakeKeepGoingRepository())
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

    private fun TestScope.closingWith(news: List<TownNews>): TodayViewModel {
        val viewModel: TodayViewModel = shownWith(news)
        viewModel.onIntent(TodayIntent.NewsCloseTapped)
        runCurrent()
        return viewModel
    }

    private fun TestScope.readAgain(viewModel: TodayViewModel, answer: ReportReadResult? = null) {
        viewModel.onIntent(TodayIntent.ScreenShown)
        answer?.let(reports::answerRead)
        runCurrent()
    }

    private fun whatHappenedOf(viewModel: TodayViewModel): TodayUiState.WhatHappened? =
        (viewModel.state.value as TodayUiState.Content).whatHappened

    private companion object {
        val firstLesson: LessonId = LessonId("lesson-1")
        val at: Instant = readAt - 20.minutes
        val site: TownSite = TownSite(region = 1, area = 2, site = 3)
        val laterReadAt: Instant = readAt + 2.minutes
        val idle: TodayUiState.NewsClose = TodayUiState.NewsClose.Idle
        val unreachable: TodayUiState.NewsClose = TodayUiState.NewsClose.Unreachable
        val farmBuilt: TownNews = TownNews.BuildingWorkFinished(at, TownBuildingKind.Farm, level = 2)
        val jobBack: TownNews = TownNews.JobBack(at, site, pay = emptyList())
        val hired: TownNews = TownNews.HiringDelivered(at, TownHireKind.Worker, count = 2)
        val lessonStudied: TownNews = TownNews.LessonStudied(at)
        val skillEarned: TownNews = TownNews.SkillEarned(at, TownResourceKind.Food, ratePercent = 5)
        val becameCity: TownNews = TownNews.BecameCity(at)
        val laterHired: TownNews = TownNews.HiringDelivered(readAt + 1.minutes, TownHireKind.Worker, count = 1)
        val laterReport: ReportReadResult = ReportReadResult.Read(reportOf(listOf(laterHired, farmBuilt), laterReadAt))

        fun reportOf(news: List<TownNews>, servedAt: Instant = readAt): TownReport =
            TownReport(dueCount = 0, readFirst = emptyList(), nextDueAt = null, news = news, readAt = servedAt)
    }
}
