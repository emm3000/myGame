package com.emm.mygame.feature.today

import com.emm.mygame.core.model.town.HeldTown
import com.emm.mygame.core.model.town.ReadAnswer
import com.emm.mygame.core.model.town.ReadFollower
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownRepository
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.model.town.building.TownWorkResult
import com.emm.mygame.core.model.town.failedReadRetry
import com.emm.mygame.core.model.town.serverNow
import com.emm.mygame.core.projection.repaintDelay
import com.emm.mygame.core.projection.town.building.StartStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class TodayTown(
    private val towns: TownRepository,
    private val scope: CoroutineScope,
    private val clock: Clock,
    private val onChange: () -> Unit,
    private val onReadAgain: () -> Unit,
) {

    private var held: HeldTown? = null

    private var build: StartStatus = StartStatus.Idle

    private var isShown: Boolean = false

    private var reading: Job? = null

    private var following: Job? = null

    private val follower: ReadFollower<TownSnapshot> = object : ReadFollower<TownSnapshot>() {
        override fun now(): Instant = this@TodayTown.now()

        override fun draw(held: TownSnapshot): Unit = onChange()

        override suspend fun read(): ReadAnswer<TownSnapshot> {
            onReadAgain()
            return when (val answer: TownReadResult = towns.read()) {
                is TownReadResult.Read -> ReadAnswer.Read(answer.town)
                TownReadResult.NoTown -> ReadAnswer.Ended
                TownReadResult.Unreachable -> ReadAnswer.Unreachable
            }
        }

        override fun nextReadAfter(held: TownSnapshot, now: Instant): Instant? =
            held.work.slot?.finishesAt?.takeIf { finish: Instant -> finish > now }

        override fun repaintIn(held: TownSnapshot, now: Instant): Duration =
            held.shownLeftAt(now)?.let(::repaintDelay) ?: Duration.INFINITE
    }

    fun followAnswers() {
        scope.launch { towns.town.collect(::hold) }
    }

    fun show() {
        isShown = true
        follow()
        read()
    }

    fun hide() {
        isShown = false
        following?.cancel()
    }

    fun build(building: TownBuildingKind) {
        if (held == null || build is StartStatus.Waiting) return
        build = StartStatus.Waiting(building)
        onChange()
        scope.launch {
            build = when (val answer: TownWorkResult = towns.startWork(building)) {
                is TownWorkResult.Answered -> StartStatus.Idle
                is TownWorkResult.Refused -> StartStatus.Refused(building, answer.refusal)
                TownWorkResult.Unreachable -> StartStatus.Unreachable(building)
            }
            onChange()
        }
    }

    fun rowsWith(whatHappened: TodayUiState.WhatHappened?): TodayUiState.TownRows? = held?.let { shown: HeldTown ->
        shown.town.rowsAt(now(), shown.gap, whatHappened, build)
    }

    private fun read() {
        if (reading?.isActive == true) return
        reading = scope.launch {
            if (towns.read() == TownReadResult.Unreachable && held == null) readLater()
        }
    }

    private fun readLater() {
        if (!isShown) return
        following?.cancel()
        following = scope.launch {
            delay(failedReadRetry)
            read()
        }
    }

    private fun hold(next: HeldTown?) {
        held = next
        if (build !is StartStatus.Waiting) build = StartStatus.Idle
        onChange()
        follow()
    }

    private fun follow() {
        following?.cancel()
        val town: TownSnapshot = held?.town ?: return
        if (!isShown) return
        following = scope.launch { follower.follow(town, firstReadAt = town.work.slot?.finishesAt) }
    }

    private fun TownSnapshot.shownLeftAt(now: Instant): Duration? {
        val workLeft: Duration? = work.slot?.let { running: TownSnapshot.WorkItem -> running.finishesAt - now }
            ?.takeIf(Duration::isPositive)
        return listOfNotNull(workLeft, nearestReadyLeftAt(now, held?.gap ?: Duration.ZERO)).minOrNull()
    }

    private fun now(): Instant = serverNow(clock, held?.gap ?: Duration.ZERO)
}
