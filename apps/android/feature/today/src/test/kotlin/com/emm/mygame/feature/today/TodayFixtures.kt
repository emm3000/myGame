package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSite
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.guidance.NextStep
import com.emm.mygame.core.model.town.hiring.TownHireKind
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.testing.FakeKeepGoingRepository
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeReportRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.testing.lessonsDone
import com.emm.mygame.core.testing.townOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope

internal val readAt: Instant = Instant.parse("2026-11-05T10:00:00Z")

internal fun TestScope.todayViewModelOf(
    learner: FakeLearnerRepository,
    towns: FakeTownRepository,
    reports: FakeReportRepository,
    frames: FakeKeepGoingRepository,
    voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true),
    recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true),
): TodayViewModel = TodayViewModel(learner, towns, reports, frames, voice, recorder, TestClock(testScheduler, readAt))

internal fun newLearner(
    nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
    isFirstLessonStudied: Boolean = false,
    nextDueAt: Instant? = null,
    answeredAt: Instant = readAt,
): LearnerSnapshot = LearnerSnapshot(
    lessons = listOf(learnerLessonOf(LessonId("lesson-1"), isStudied = isFirstLessonStudied)),
    texts = emptyList(),
    hasBandStarted = false,
    bandLines = emptyList(),
    retainedWords = null,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = nextDueAt,
    readAt = answeredAt,
)

internal fun newTown(
    nextStep: NextStep = lessonsDone,
    lessonSlot: TownSnapshot.LessonSlot? = null,
    work: TownSnapshot.WorkItem? = null,
    job: TownSnapshot.Job? = null,
    buildings: List<TownSnapshot.Building>? = null,
    stocks: List<TownSnapshot.Stock> = emptyList(),
    away: TownSnapshot.Away? = null,
): TownSnapshot = townOf(readAt, nextStep = nextStep, lessonSlot = lessonSlot).let { town: TownSnapshot ->
    town.copy(
        work = town.work.copy(slot = work),
        job = job,
        buildings = buildings ?: town.buildings,
        stocks = stocks,
        away = away,
    )
}

internal fun townRowsOf(
    gained: List<TownSnapshot.Cost> = emptyList(),
    whatHappened: TodayUiState.WhatHappened? = null,
    work: TodayUiState.RunningWork? = null,
    canDo: List<TodayUiState.CanDo> = emptyList(),
    locked: List<TodayUiState.Locked> = emptyList(),
    build: StartStatus = StartStatus.Idle,
): TodayUiState.TownRows = TodayUiState.TownRows(
    gained = gained,
    whatHappened = whatHappened,
    work = work,
    job = null,
    canDo = canDo,
    locked = locked,
    build = build,
)

internal fun nextLevelOf(
    kind: TownBuildingKind,
    money: Long,
    people: Int = 1,
    wordsNeeded: TownSnapshot.WordsNeeded? = null,
): TownSnapshot.Building = TownSnapshot.Building(
    kind = kind,
    level = 1,
    next = TownSnapshot.NextLevel(
        level = 2,
        costs = listOf(TownSnapshot.Cost(TownResourceKind.Money, money)),
        duration = 3.minutes,
        people = people,
        wordsNeeded = wordsNeeded,
    ),
)

internal fun moneyHeld(amount: Long, ratePerHour: Double = 0.0): TownSnapshot.Stock = TownSnapshot.Stock(
    kind = TownResourceKind.Money,
    amount = amount,
    ratePerHour = ratePerHour,
    capacity = 1_000,
    fullAt = null,
)

internal fun farmWorkLasting(lasting: Duration): TownSnapshot.WorkItem = TownSnapshot.WorkItem(
    building = TownBuildingKind.Farm,
    level = 2,
    startsAt = readAt,
    finishesAt = readAt + lasting,
)

internal fun jobOnTheWayLasting(lasting: Duration): TownSnapshot.Job = TownSnapshot.Job(
    site = TownSite(region = 1, area = 1, site = 3),
    team = mapOf(TownHireKind.Worker to 3, TownHireKind.Truck to 1),
    task = TownSnapshot.JobTask.Hours(hours = 2),
    pay = mapOf(TownResourceKind.Money to 40L),
    phase = TownSnapshot.JobPhase.Outbound,
    sentAt = readAt,
    arrivesAt = readAt + lasting,
    leavesAt = readAt + lasting + 2.hours,
    returnsAt = readAt + lasting + 2.hours + lasting,
    calledBackAt = null,
)

private fun learnerLessonOf(id: LessonId, isStudied: Boolean): LearnerSnapshot.Lesson = LearnerSnapshot.Lesson(
    id = id,
    theme = "A day at work",
    isStudied = isStudied,
    isRetained = false,
    wordCount = 5,
    enteringWordCount = 5,
    readings = emptyList(),
    standings = emptyList(),
)
