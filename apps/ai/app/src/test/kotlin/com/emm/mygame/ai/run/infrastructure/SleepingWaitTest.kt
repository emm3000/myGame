package com.emm.mygame.ai.run.infrastructure

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class SleepingWaitTest {
    private val now: Instant = Instant.parse("2026-12-03T10:00:00Z")
    private val wait: SleepingWait = SleepingWait(InstantSource.fixed(now))

    private fun elapsedWaitingUntil(instant: Instant): Duration {
        val started: Long = System.nanoTime()
        wait.until(instant)
        return Duration.ofNanos(System.nanoTime() - started)
    }

    @Test
    fun `it sleeps until the instant by the clock it is given`() {
        val elapsed: Duration = elapsedWaitingUntil(now.plusMillis(200))

        assertTrue(elapsed >= Duration.ofMillis(200), "slept $elapsed")
    }

    @Test
    fun `an instant the clock has already passed returns without sleeping`() {
        val elapsed: Duration = elapsedWaitingUntil(now.minus(Duration.ofHours(1)))

        assertTrue(elapsed < Duration.ofMillis(200), "slept $elapsed")
    }
}
