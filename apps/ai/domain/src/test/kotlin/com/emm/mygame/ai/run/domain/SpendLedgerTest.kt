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

        reservation.settle(TokenUsage.WithUsage(tokens = 120))

        assertEquals(RequestsAndTokens(requests = 9, tokens = 880), ledger.left())
    }

    @Test
    fun `a request that ends with no usage keeps its whole reservation`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)

        reservation.settle(TokenUsage.NoUsage)

        assertEquals(RequestsAndTokens(requests = 9, tokens = 700), ledger.left())
    }

    @Test
    fun `a usage above its reservation answers the failure that names both`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        val reservation: SpendLedger.Reservation = reserved(ledger, tokens = 300)

        val settled: Outcome<Unit> = reservation.settle(TokenUsage.WithUsage(tokens = 450))

        val failure = RunFailure.UsageAboveReservation(reservedTokens = 300, usedTokens = 450)
        assertEquals(Outcome.Failure(failure), settled)
    }

    @Test
    fun `a usage of the largest Long on a later request answers the failure that names both, never throwing`() {
        val ledger = SpendLedger(cap = RequestsAndTokens(requests = 10, tokens = 1_000))
        reserved(ledger, tokens = 500).settle(TokenUsage.WithUsage(tokens = 400))
        val secondRequest: SpendLedger.Reservation = reserved(ledger, tokens = 500)

        val settled: Outcome<Unit> = secondRequest.settle(TokenUsage.WithUsage(tokens = Long.MAX_VALUE))

        val failure = RunFailure.UsageAboveReservation(reservedTokens = 500, usedTokens = Long.MAX_VALUE)
        assertEquals(Outcome.Failure(failure), settled)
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

    private fun reserved(ledger: SpendLedger, tokens: Long): SpendLedger.Reservation {
        val outcome: Outcome<SpendLedger.Reservation> = ledger.reserve(tokens = tokens)
        assertInstanceOf(Outcome.Success::class.java, outcome)
        return (outcome as Outcome.Success).value
    }
}
