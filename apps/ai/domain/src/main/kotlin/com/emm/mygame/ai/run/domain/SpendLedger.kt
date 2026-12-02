package com.emm.mygame.ai.run.domain

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class SpendLedger(private val cap: RequestsAndTokens) {
    private val count: AtomicReference<LedgerCount> =
        AtomicReference(LedgerCount(reserved = RequestsAndTokens(0, 0), isPastLargestLong = false))

    fun reserve(tokens: Long): Outcome<Reservation> {
        val most = RequestsAndTokens(requests = 1, tokens = tokens)
        while (true) {
            val before: LedgerCount = count.get()
            val after: RequestsAndTokens? = before.reserved.plusOrNull(most)
            if (before.isPastLargestLong || after == null || after.exceeds(cap)) {
                return Outcome.Failure(RunFailure.CapReached(most = most, left = before.reserved.leftUnder(cap)))
            }
            val reservedAfter: LedgerCount = before.copy(reserved = after)
            if (count.compareAndSet(before, reservedAfter)) return Outcome.Success(Reservation(mostTokens = tokens))
        }
    }

    fun left(): RequestsAndTokens = count.get().reserved.leftUnder(cap)

    inner class Reservation internal constructor(val mostTokens: Long) {
        private val isSettled: AtomicBoolean = AtomicBoolean(false)

        fun settle(end: RequestEnd): Outcome<Unit> {
            if (!isSettled.compareAndSet(false, true)) return Outcome.Failure(RunFailure.ReservationAlreadySettled)
            if (end !is RequestEnd.WithUsage) return Outcome.Success(Unit)
            count.updateAndGet { before: LedgerCount -> before.withTokensMovedBy(end.tokens - mostTokens) }
            if (end.tokens <= mostTokens) return Outcome.Success(Unit)
            val failure = RunFailure.UsageAboveReservation(reservedTokens = mostTokens, usedTokens = end.tokens)
            return Outcome.Failure(failure)
        }
    }
}

private data class LedgerCount(val reserved: RequestsAndTokens, val isPastLargestLong: Boolean) {
    fun withTokensMovedBy(change: Long): LedgerCount {
        if (isPastLargestLong) return this
        if (change > Long.MAX_VALUE - reserved.tokens) {
            return LedgerCount(reserved = reserved.copy(tokens = Long.MAX_VALUE), isPastLargestLong = true)
        }
        return copy(reserved = reserved.copy(tokens = reserved.tokens + change))
    }
}
