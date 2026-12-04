package com.emm.mygame.ai.run.domain

class SpendLedger(val cap: RequestsAndTokens) {
    private var reserved: RequestsAndTokens = RequestsAndTokens(requests = 0, tokens = 0)

    fun reserve(tokens: Long): Outcome<Reservation> {
        val most = RequestsAndTokens(requests = 1, tokens = tokens)
        val after: RequestsAndTokens = reserved + most
        if (after.exceeds(cap)) return Outcome.Failure(RunFailure.CapReached(most = most, left = left()))
        reserved = after
        return Outcome.Success(Reservation(mostTokens = tokens))
    }

    fun left(): RequestsAndTokens = reserved.leftUnder(cap)

    inner class Reservation internal constructor(val mostTokens: Long) {
        fun settle(end: RequestEnd): Outcome<Unit> {
            if (end !is RequestEnd.WithUsage) return Outcome.Success(Unit)
            reserved = reserved.copy(tokens = reserved.tokens + end.tokens - mostTokens)
            if (end.tokens <= mostTokens) return Outcome.Success(Unit)
            val failure = RunFailure.UsageAboveReservation(reservedTokens = mostTokens, usedTokens = end.tokens)
            return Outcome.Failure(failure)
        }
    }
}
