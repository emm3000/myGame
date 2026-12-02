package com.emm.mygame.ai.run.domain

import java.util.concurrent.atomic.AtomicLong

class SpendLedger(private val cap: MicroDollars) {
    private val committed: AtomicLong = AtomicLong(0)

    fun reserve(most: MicroDollars): Outcome<Reservation> {
        while (true) {
            val before: MicroDollars = MicroDollars(committed.get())
            val after: MicroDollars? = before.plusOrNull(most)
            if (after == null || after > cap) return Outcome.Failure(RunFailure.CapReached(most, leftAfter(before)))
            if (committed.compareAndSet(before.value, after.value)) return Outcome.Success(Reservation(most))
        }
    }

    fun settle(reservation: Reservation, end: RequestEnd): Outcome<Unit> {
        if (end !is RequestEnd.Billed) return Outcome.Success(Unit)
        val reserved: MicroDollars = reservation.most
        if (end.cost <= reserved) {
            committed.addAndGet(end.cost.value - reserved.value)
            return Outcome.Success(Unit)
        }
        chargeAboveReservation(MicroDollars(end.cost.value - reserved.value))
        return Outcome.Failure(RunFailure.BilledAboveReservation(reserved = reserved, billed = end.cost))
    }

    fun left(): MicroDollars = leftAfter(MicroDollars(committed.get()))

    private fun chargeAboveReservation(excess: MicroDollars) {
        committed.updateAndGet { before: Long ->
            (MicroDollars(before).plusOrNull(excess) ?: MicroDollars(Long.MAX_VALUE)).value
        }
    }

    private fun leftAfter(committed: MicroDollars): MicroDollars =
        MicroDollars((cap.value - committed.value).coerceAtLeast(0))
}
