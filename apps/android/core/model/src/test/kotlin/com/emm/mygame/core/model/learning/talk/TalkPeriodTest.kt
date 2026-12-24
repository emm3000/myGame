package com.emm.mygame.core.model.learning.talk

import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class TalkPeriodTest {

    private val lima: ZoneId = ZoneId.of("America/Lima")

    private val newYork: ZoneId = ZoneId.of("America/New_York")

    private val lateOnTheFirstDay: Instant = Instant.parse("2026-12-28T23:50:00-05:00")

    private val firstDay: LocalDate = LocalDate.of(2026, 12, 28)

    private val lastDay: LocalDate = LocalDate.of(2027, 1, 26)

    private fun startedLateWith(vararg finishedAt: String): TalkLog =
        TalkLog(periodStartedAt = lateOnTheFirstDay, finishedAt = finishedAt.map(Instant::parse))

    @Test
    fun `the 30 days are the day of the start and the 29 after it by the phone's calendar`() {
        val log: TalkLog = startedLateWith("2027-01-26T23:59:00-05:00", "2027-01-27T00:00:00-05:00")

        assertEquals(TalkPeriod(firstDay, lastDay, finishedOn = listOf(lastDay)), talkPeriodOf(log, lima))
    }

    @Test
    fun `a night the clocks go forward takes no hour from the last day`() {
        val log = TalkLog(
            periodStartedAt = Instant.parse("2027-02-20T00:10:00-05:00"),
            finishedAt = listOf("2027-03-21T23:59:00-04:00", "2027-03-22T00:00:00-04:00").map(Instant::parse),
        )
        val lastDayInSpring: LocalDate = LocalDate.of(2027, 3, 21)

        assertEquals(
            TalkPeriod(LocalDate.of(2027, 2, 20), lastDayInSpring, finishedOn = listOf(lastDayInSpring)),
            talkPeriodOf(log, newYork),
        )
    }

    @Test
    fun `a talk of the day before the start is out of the 30 days`() {
        val log: TalkLog = startedLateWith("2026-12-27T23:59:00-05:00", "2026-12-28T00:00:00-05:00")

        assertEquals(listOf(firstDay), talkPeriodOf(log, lima)?.finishedOn)
    }

    @Test
    fun `two talks on one day count two`() {
        val log: TalkLog = startedLateWith("2027-01-19T09:00:00-05:00", "2027-01-19T21:00:00-05:00")

        assertEquals(2, talkPeriodOf(log, lima)?.finishedOn?.size)
    }

    @Test
    fun `the last talk is the latest day, whatever the order they were stored in`() {
        val log: TalkLog = startedLateWith("2027-01-19T09:00:00-05:00", "2027-01-05T09:00:00-05:00")

        assertEquals(LocalDate.of(2027, 1, 19), talkPeriodOf(log, lima)?.lastFinishedOn)
    }

    @Test
    fun `with no talk finished the period holds none and no last day`() {
        val period: TalkPeriod? = talkPeriodOf(startedLateWith(), lima)

        assertEquals(TalkPeriod(firstDay, lastDay, finishedOn = emptyList()), period)
        assertEquals(null, period?.lastFinishedOn)
    }

    @Test
    fun `before the start there is no period, a finished talk or not`() {
        assertEquals(null, talkPeriodOf(TalkLog(periodStartedAt = null, listOf(lateOnTheFirstDay)), lima))
    }
}
