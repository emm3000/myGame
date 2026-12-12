package com.emm.mygame.feature.today

import com.emm.mygame.core.model.town.TownResourceKind
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.guidance.NextStep
import com.emm.mygame.core.model.town.jobs.nextInstant
import com.emm.mygame.core.projection.countdownTo
import com.emm.mygame.core.projection.town.building.BlockReason
import com.emm.mygame.core.projection.town.building.NextLevelLine
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.projection.town.building.blockIn
import com.emm.mygame.core.projection.town.building.lineWith
import com.emm.mygame.core.projection.town.drawnAt
import kotlin.time.Duration
import kotlin.time.Instant

internal fun TownSnapshot.rowsAt(
    now: Instant,
    gap: Duration,
    gained: List<TownSnapshot.Cost>,
    whatHappened: TodayUiState.WhatHappened?,
    build: StartStatus,
): TodayUiState.TownRows {
    val reaches: List<Reach> = reachesAt(now, gap)
    return TodayUiState.TownRows(
        gained = gained,
        whatHappened = whatHappened,
        work = work.slot?.runningAt(now, gap),
        job = job?.outAt(now, gap),
        canDo = reaches.filter { reach: Reach -> reach.block == null }
            .map { reach: Reach -> TodayUiState.CanDo(reach.building, reach.next) },
        locked = reaches.mapNotNull { reach: Reach ->
            reach.block?.let { block: BlockReason -> TodayUiState.Locked(reach.building, reach.next, block) }
        },
        build = build,
    )
}

internal fun TownSnapshot.countdownsAt(): List<Instant> = listOfNotNull(work.slot?.finishesAt, job?.nextInstant())

internal fun TownSnapshot.nearestReadyLeftAt(now: Instant, gap: Duration): Duration? = reachesAt(now, gap)
    .mapNotNull { reach: Reach -> (reach.block as? BlockReason.Resources)?.ready?.remaining }
    .filter { left: Duration -> left > Duration.ZERO }
    .minOrNull()

private data class Reach(val building: TownBuildingKind, val next: NextLevelLine, val block: BlockReason?)

private fun TownSnapshot.reachesAt(now: Instant, gap: Duration): List<Reach> {
    val drawn: Map<TownResourceKind, Long> = drawnAt(now)
    val goal: TownBuildingKind? = nextStep.goalBuilding()
    return buildings
        .mapNotNull { place: TownSnapshot.Building ->
            place.next?.lineWith(drawn)?.let { line: NextLevelLine ->
                Reach(place.kind, line, line.blockIn(this, drawn, now, gap))
            }
        }
        .sortedBy { reach: Reach -> reach.building != goal }
}

private fun NextStep.goalBuilding(): TownBuildingKind? = when (this) {
    is NextStep.LessonRunning -> goal?.building
    is NextStep.CaughtUp -> goal?.building
    is NextStep.Reviews, is NextStep.HoldoutCheck, is NextStep.ReleasedLesson, is NextStep.LessonToStudy -> null
}

private fun TownSnapshot.WorkItem.runningAt(now: Instant, gap: Duration): TodayUiState.RunningWork =
    TodayUiState.RunningWork(
        building = building,
        level = level,
        remaining = countdownTo(finishesAt = finishesAt, now = now),
        finishesAt = finishesAt - gap,
    )

private fun TownSnapshot.Job.outAt(now: Instant, gap: Duration): TodayUiState.JobOut {
    val next: Instant = nextInstant()
    return TodayUiState.JobOut(
        phase = phase,
        remaining = countdownTo(finishesAt = next, now = now),
        finishesAt = next - gap,
    )
}
