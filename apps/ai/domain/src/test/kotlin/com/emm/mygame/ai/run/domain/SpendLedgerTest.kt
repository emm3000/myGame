package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class SpendLedgerTest {
    @Test
    fun `a request that fits is reserved and lowers what is left by one request and its most tokens`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))

        ledger.reserve(tokens = 300)

        assertEquals(RequestsAndTokens(requests = 9, tokens = 700), ledger.left())
    }

    @Test
    fun `a request past the tokens left is refused with the cap-reached failure naming both counts`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        ledger.reserve(tokens = 800)

        val refusal: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = 201)

        val capReached = RunFailure.CapReached(
            most = RequestsAndTokens(requests = 1, tokens = 201),
            left = RequestsAndTokens(requests = 9, tokens = 200),
        )
        assertEquals(Outcome.Failure(capReached), refusal)
    }

    @Test
    fun `a refused request reserves nothing`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        ledger.reserve(tokens = 800)

        ledger.reserve(tokens = 201)

        assertEquals(RequestsAndTokens(requests = 9, tokens = 200), ledger.left())
    }

    @Test
    fun `a usage gives back the most tokens less the used and keeps the request counted`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)

        reservation.settle(RequestEnd.WithUsage(tokens = 120))

        assertEquals(RequestsAndTokens(requests = 9, tokens = 880), ledger.left())
    }

    @Test
    fun `a request that ends with no usage keeps its whole reservation`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)

        reservation.settle(RequestEnd.NoUsage)

        assertEquals(RequestsAndTokens(requests = 9, tokens = 700), ledger.left())
    }

    @Test
    fun `a usage above its reservation answers the failure that names both`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)

        val settled: Outcome<Unit> = reservation.settle(RequestEnd.WithUsage(tokens = 450))

        val failure = RunFailure.UsageAboveReservation(reservedTokens = 300, usedTokens = 450)
        assertEquals(Outcome.Failure(failure), settled)
    }

    @Test
    fun `a usage above its reservation is counted in full`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)

        reservation.settle(RequestEnd.WithUsage(tokens = 450))

        assertEquals(RequestsAndTokens(requests = 9, tokens = 550), ledger.left())
    }

    @Test
    fun `a usage above its reservation is counted in full, so a later give-back starts from the whole usage`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val overUsed: SpendLedger.Reservation = reserved(ledger, tokens = 500)
        val usedNothing: SpendLedger.Reservation = reserved(ledger, tokens = 400)
        overUsed.settle(RequestEnd.WithUsage(tokens = 800))

        usedNothing.settle(RequestEnd.WithUsage(tokens = 0))

        assertEquals(RequestsAndTokens(requests = 8, tokens = 200), ledger.left())
    }

    @Test
    fun `nothing is left once a usage above its reservation passes the cap`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 900)

        reservation.settle(RequestEnd.WithUsage(tokens = 1_200))

        assertEquals(RequestsAndTokens(requests = 9, tokens = 0), ledger.left())
    }

    @Test
    fun `a second settle of one reservation is refused as already settled`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)
        reservation.settle(RequestEnd.WithUsage(tokens = 0))

        val secondSettle: Outcome<Unit> = reservation.settle(RequestEnd.WithUsage(tokens = 0))

        assertEquals(Outcome.Failure(RunFailure.ReservationAlreadySettled), secondSettle)
    }

    @Test
    fun `a second settle of one reservation gives nothing back`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val settledTwice: SpendLedger.Reservation = reserved(ledger, tokens = 300)
        reserved(ledger, tokens = 300)
        settledTwice.settle(RequestEnd.WithUsage(tokens = 0))

        settledTwice.settle(RequestEnd.WithUsage(tokens = 0))

        assertEquals(RequestsAndTokens(requests = 8, tokens = 700), ledger.left())
    }

    @Test
    fun `a usage that passes the largest Long of tokens refuses every later request, never wrapped`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = Long.MAX_VALUE))
        val overUsed: SpendLedger.Reservation = reserved(ledger, tokens = 1)
        reserved(ledger, tokens = 1)
        overUsed.settle(RequestEnd.WithUsage(tokens = Long.MAX_VALUE))

        val refusal: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = 1)

        val capReached = RunFailure.CapReached(
            most = RequestsAndTokens(requests = 1, tokens = 1),
            left = RequestsAndTokens(requests = 8, tokens = 0),
        )
        assertEquals(Outcome.Failure(capReached), refusal)
    }

    @Test
    fun `a give-back after a usage passed the largest Long of tokens still refuses every later request`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = Long.MAX_VALUE))
        val overUsed: SpendLedger.Reservation = reserved(ledger, tokens = 1)
        val givesBack: SpendLedger.Reservation = reserved(ledger, tokens = 1_000)
        overUsed.settle(RequestEnd.WithUsage(tokens = Long.MAX_VALUE))
        givesBack.settle(RequestEnd.WithUsage(tokens = 0))

        val refusal: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = 1)

        val capReached = RunFailure.CapReached(
            most = RequestsAndTokens(requests = 1, tokens = 1),
            left = RequestsAndTokens(requests = 8, tokens = 0),
        )
        assertEquals(Outcome.Failure(capReached), refusal)
    }

    @Test
    fun `a reservation counts exactly one request, whatever its tokens`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 1, tokens = 1_000))
        ledger.reserve(tokens = 300)

        val refusal: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = 300)

        val capReached = RunFailure.CapReached(
            most = RequestsAndTokens(requests = 1, tokens = 300),
            left = RequestsAndTokens(requests = 0, tokens = 700),
        )
        assertEquals(Outcome.Failure(capReached), refusal)
    }

    @Test
    fun `a give-back from a count that reached the largest Long without passing it is given back`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = Long.MAX_VALUE))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = Long.MAX_VALUE)

        reservation.settle(RequestEnd.WithUsage(tokens = 0))

        assertEquals(RequestsAndTokens(requests = 9, tokens = Long.MAX_VALUE), ledger.left())
    }

    private fun reserved(ledger: SpendLedger, tokens: Long): SpendLedger.Reservation {
        val outcome: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = tokens)
        assertInstanceOf(Outcome.Success::class.java, outcome)
        return (outcome as Outcome.Success).value
    }
}
