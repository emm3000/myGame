package com.emm.mygame.ai.run.domain

import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.atomic.AtomicReference

private val oneMinute: Duration = Duration.ofMinutes(1)

class MinutePacer(private val row: ModelLimits, private val clock: InstantSource) {
    private val bookings: AtomicReference<List<Booking>> = AtomicReference(emptyList())

    fun book(call: ModelCall): Outcome<Instant> {
        val most: RequestsAndTokens = row.mostOf(call)
        if (row.perMinute.isPassedBy(most)) {
            return Outcome.Failure(RunFailure.RequestOverMinuteLimit(call.model, most, row.perMinute))
        }
        while (true) {
            val before: List<Booking> = bookings.get()
            val booking = Booking(at = firstInstantThatFits(before, most), most = most)
            val after: List<Booking> = before.filter { booked: Booking -> booked.countsAt(booking.at) } + booking
            if (bookings.compareAndSet(before, after)) return Outcome.Success(booking.at)
        }
    }

    private fun firstInstantThatFits(before: List<Booking>, most: RequestsAndTokens): Instant {
        var at: Instant = maxOf(clock.instant(), before.lastOrNull()?.at ?: Instant.MIN)
        while (true) {
            val inMinute: List<Booking> = before.filter { booked: Booking -> booked.countsAt(at) }
            if (fits(inMinute, most)) return at
            at = inMinute.first().leavesAt
        }
    }

    private fun fits(inMinute: List<Booking>, most: RequestsAndTokens): Boolean {
        var count: RequestsAndTokens = most
        for (booked: Booking in inMinute) {
            count = count.plusOrNull(booked.most) ?: return false
        }
        return !row.perMinute.isPassedBy(count)
    }
}

private data class Booking(val at: Instant, val most: RequestsAndTokens) {
    val leavesAt: Instant = at.plus(oneMinute)

    fun countsAt(instant: Instant): Boolean = leavesAt.isAfter(instant)
}
