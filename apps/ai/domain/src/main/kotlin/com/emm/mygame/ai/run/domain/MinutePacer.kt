package com.emm.mygame.ai.run.domain

import java.time.Duration
import java.time.Instant
import java.time.InstantSource

private val oneMinute: Duration = Duration.ofMinutes(1)

class MinutePacer(private val row: ModelLimits, private val clock: InstantSource) {
    private var bookings: List<Booking> = emptyList()

    fun book(call: ModelCall): Outcome<Instant> {
        val most: RequestsAndTokens = row.mostOf(call)
        if (row.perMinute.isPassedBy(most)) {
            return Outcome.Failure(RunFailure.RequestOverMinuteLimit(call.model, most, row.perMinute))
        }
        val at: Instant = firstInstantThatFits(most)
        bookings = bookings.filter { booked: Booking -> booked.countsAt(at) } + Booking(at = at, most = most)
        return Outcome.Success(at)
    }

    private fun firstInstantThatFits(most: RequestsAndTokens): Instant {
        var at: Instant = maxOf(clock.instant(), bookings.lastOrNull()?.at ?: Instant.MIN)
        while (true) {
            val inMinute: List<Booking> = bookings.filter { booked: Booking -> booked.countsAt(at) }
            val count: RequestsAndTokens = inMinute.fold(most) { sum: RequestsAndTokens, booked: Booking ->
                sum + booked.most
            }
            if (!row.perMinute.isPassedBy(count)) return at
            at = inMinute.first().leavesAt
        }
    }
}

private data class Booking(val at: Instant, val most: RequestsAndTokens) {
    val leavesAt: Instant = at.plus(oneMinute)

    fun countsAt(instant: Instant): Boolean = leavesAt.isAfter(instant)
}
