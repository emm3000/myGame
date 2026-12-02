package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class SpendLedgerTest {
    @Test
    fun `a request that fits is reserved and lowers what is left by its most`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))

        ledger.reserve(MicroDollars(300))

        assertEquals(MicroDollars(700), ledger.left())
    }

    @Test
    fun `a request that does not fit what is left is refused with the cap-reached failure`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        ledger.reserve(MicroDollars(800))

        val refusal: Outcome<SpendLedger.Reservation> = ledger.reserve(MicroDollars(201))

        val capReached = RunFailure.CapReached(most = MicroDollars(201), left = MicroDollars(200))
        assertEquals(Outcome.Failure(capReached), refusal)
    }

    @Test
    fun `a refused request reserves nothing`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        ledger.reserve(MicroDollars(800))

        ledger.reserve(MicroDollars(201))

        assertEquals(MicroDollars(200), ledger.left())
    }

    @Test
    fun `a usage gives back the most less the billed cost`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, MicroDollars(300))

        reservation.settle(RequestEnd.Billed(cost = MicroDollars(120)))

        assertEquals(MicroDollars(880), ledger.left())
    }

    @Test
    fun `a request that ends with no usage keeps its whole reservation`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, MicroDollars(300))

        reservation.settle(RequestEnd.NoUsage)

        assertEquals(MicroDollars(700), ledger.left())
    }

    @Test
    fun `a bill above its reservation answers the failure that names both`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, MicroDollars(300))

        val settled: Outcome<Unit> = reservation.settle(RequestEnd.Billed(cost = MicroDollars(450)))

        val failure = RunFailure.BilledAboveReservation(reserved = MicroDollars(300), billed = MicroDollars(450))
        assertEquals(Outcome.Failure(failure), settled)
    }

    @Test
    fun `a bill above its reservation is counted in full, so a later give-back starts from the whole bill`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val overBilled: SpendLedger.Reservation = reserved(ledger, MicroDollars(500))
        val billedNothing: SpendLedger.Reservation = reserved(ledger, MicroDollars(400))
        overBilled.settle(RequestEnd.Billed(cost = MicroDollars(800)))

        billedNothing.settle(RequestEnd.Billed(cost = MicroDollars(0)))

        assertEquals(MicroDollars(200), ledger.left())
    }

    @Test
    fun `nothing is left once a bill above its reservation passes the cap`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, MicroDollars(900))

        reservation.settle(RequestEnd.Billed(cost = MicroDollars(1_200)))

        assertEquals(MicroDollars(0), ledger.left())
    }

    @Test
    fun `a bill that passes the largest count of micro-dollars refuses every later request, never wrapped`() {
        val ledger = SpendLedger(cap = MicroDollars(Long.MAX_VALUE))
        val overBilled: SpendLedger.Reservation = reserved(ledger, MicroDollars(1))
        reserved(ledger, MicroDollars(1))
        overBilled.settle(RequestEnd.Billed(cost = MicroDollars(Long.MAX_VALUE)))

        val refusal: Outcome<SpendLedger.Reservation> = ledger.reserve(MicroDollars(1))

        assertEquals(Outcome.Failure(RunFailure.CapReached(most = MicroDollars(1), left = MicroDollars(0))), refusal)
    }

    @Test
    fun `a second settle of one reservation is refused as already settled`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, MicroDollars(300))
        reservation.settle(RequestEnd.Billed(cost = MicroDollars(0)))

        val secondSettle: Outcome<Unit> = reservation.settle(RequestEnd.Billed(cost = MicroDollars(0)))

        assertEquals(Outcome.Failure(RunFailure.ReservationAlreadySettled), secondSettle)
    }

    @Test
    fun `a second settle of one reservation gives nothing back`() {
        val ledger = SpendLedger(cap = MicroDollars(1_000))
        val settledTwice: SpendLedger.Reservation = reserved(ledger, MicroDollars(300))
        reserved(ledger, MicroDollars(300))
        settledTwice.settle(RequestEnd.Billed(cost = MicroDollars(0)))

        settledTwice.settle(RequestEnd.Billed(cost = MicroDollars(0)))

        assertEquals(MicroDollars(700), ledger.left())
    }

    private fun reserved(ledger: SpendLedger, most: MicroDollars): SpendLedger.Reservation {
        val outcome: Outcome<SpendLedger.Reservation> = ledger.reserve(most)
        assertInstanceOf(Outcome.Success::class.java, outcome)
        return (outcome as Outcome.Success).value
    }
}
