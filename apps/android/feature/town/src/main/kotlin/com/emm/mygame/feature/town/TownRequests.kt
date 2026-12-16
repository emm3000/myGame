package com.emm.mygame.feature.town

import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.feature.town.building.work.StopStatus

internal data class TownRequests(
    val start: StartStatus,
    val stop: StopStatus,
) {

    fun keptAfterRead(): TownRequests = TownRequests(
        start = if (start is StartStatus.Waiting) start else StartStatus.Idle,
        stop = if (stop is StopStatus.Waiting) stop else StopStatus.Idle,
    )

    fun startAnswered(): TownRequests = keptAfterRead().copy(start = StartStatus.Idle)

    fun stopAnswered(): TownRequests = keptAfterRead().copy(stop = StopStatus.Idle)

    companion object {
        val none: TownRequests = TownRequests(
            start = StartStatus.Idle,
            stop = StopStatus.Idle,
        )
    }
}
