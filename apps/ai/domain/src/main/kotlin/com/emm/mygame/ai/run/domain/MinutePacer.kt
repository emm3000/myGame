package com.emm.mygame.ai.run.domain

import java.time.Duration
import java.time.Instant
import java.time.InstantSource

private val oneMinute: Duration = Duration.ofMinutes(1)

class MinutePacer(private val modelLimits: ModelLimits, private val clock: InstantSource) {
    private var bookings: List<Booking> = emptyList()

    fun book(call: ModelCall): Outcome<Instant> {
        val worstCase: RequestsAndTokens = modelLimits.worstCaseOf(call)
        if (modelLimits.perMinute.isPassedBy(worstCase)) {
            return Outcome.Failure(RunFailure.RequestOverMinuteLimit(call.model, worstCase, modelLimits.perMinute))
        }
        val at: Instant = firstInstantThatFits(worstCase)
        bookings = bookings.filter { booked: Booking -> booked.countsAt(at) } + Booking(at = at, worstCase = worstCase)
        return Outcome.Success(at)
    }

    private fun firstInstantThatFits(worstCase: RequestsAndTokens): Instant {
        var at: Instant = maxOf(clock.instant(), bookings.lastOrNull()?.at ?: Instant.MIN)
        while (true) {
            val inMinute: List<Booking> = bookings.filter { booked: Booking -> booked.countsAt(at) }
            val count: RequestsAndTokens = inMinute.fold(worstCase) { sum: RequestsAndTokens, booked: Booking ->
                sum + booked.worstCase
            }
            if (!modelLimits.perMinute.isPassedBy(count)) return at
            at = inMinute.first().leavesAt
        }
    }
}

private data class Booking(val at: Instant, val worstCase: RequestsAndTokens) {
    val leavesAt: Instant = at.plus(oneMinute)

    fun countsAt(instant: Instant): Boolean = leavesAt.isAfter(instant)
}
