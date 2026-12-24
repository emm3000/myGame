package com.emm.mygame.core.projection

import java.time.ZoneId
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class UntilMidnightTest {

    private val madrid: ZoneId = ZoneId.of("Europe/Madrid")

    @Test
    fun `waits for the midnight of the learner's zone`() {
        assertEquals(90.minutes, untilMidnight(Instant.parse("2026-11-02T21:30:00Z"), madrid))
    }

    @Test
    fun `waits a whole day from midnight itself`() {
        assertEquals(24.hours, untilMidnight(Instant.parse("2026-11-02T23:00:00Z"), madrid))
    }

    @Test
    fun `waits an hour more on the day the clocks go back`() {
        assertEquals(25.hours, untilMidnight(Instant.parse("2026-10-24T22:00:00Z"), madrid))
    }

    @Test
    fun `waits an hour less on the day the clocks go forward`() {
        assertEquals(23.hours, untilMidnight(Instant.parse("2026-03-28T23:00:00Z"), madrid))
    }
}
