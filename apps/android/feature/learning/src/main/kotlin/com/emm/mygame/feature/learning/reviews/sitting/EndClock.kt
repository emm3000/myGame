package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.reads.serverNow
import com.emm.mygame.core.projection.untilMidnight
import java.time.ZoneId
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

internal class EndClock(
    private val clock: Clock,
    private val zone: () -> ZoneId,
    private val gap: () -> Duration,
) {

    fun now(): Instant = serverNow(clock, gap())

    fun onPhone(): Instant = clock.now()

    fun midnightIn(): Duration = untilMidnight(clock.now(), zone())
}
