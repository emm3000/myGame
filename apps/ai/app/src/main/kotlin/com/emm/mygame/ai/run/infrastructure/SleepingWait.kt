package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.TimeUnit

class SleepingWait(private val clock: InstantSource) : Wait {
    override fun until(instant: Instant) {
        val left: Duration = Duration.between(clock.instant(), instant)
        if (left > Duration.ZERO) TimeUnit.NANOSECONDS.sleep(left.toNanos())
    }
}
