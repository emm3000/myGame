package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RunPlanTest {
    private val prices: PriceTable = datedPrices()

    @Test
    fun `the sum counts the candidate's call on each example and the judge's call on each answer`() {
        val unretriedRun: RunPlan = workedExampleRun(retryCount = 0)

        assertEquals(Outcome.Success(MicroDollars(7_600_000)), unretriedRun.mostItCanSpend(prices))
    }

    @Test
    fun `each call counts once and once more for each retry`() {
        val onceRetriedRun: RunPlan = workedExampleRun(retryCount = 1)

        assertEquals(Outcome.Success(MicroDollars(15_200_000)), onceRetriedRun.mostItCanSpend(prices))
    }

    @Test
    fun `the ADR's worked example with 2 retries sums to 22 800 000 micro-dollars`() {
        val twiceRetriedRun: RunPlan = workedExampleRun(retryCount = 2)

        assertEquals(Outcome.Success(MicroDollars(22_800_000)), twiceRetriedRun.mostItCanSpend(prices))
    }

    @Test
    fun `a judge absent from the dated price table refuses the sum`() {
        val unpricedJudgeRun: RunPlan = workedExampleRun(retryCount = 2)
            .copy(judge = uncachedCall(model = UNPRICED, promptTokens = 2_500, maxOutputTokens = 500))

        assertEquals(Outcome.Failure(RunFailure.ModelNotPriced(UNPRICED)), unpricedJudgeRun.mostItCanSpend(prices))
    }

    @Test
    fun `a run whose sum passes its cap is refused`() {
        val runCappedAtSixDollars: RunPlan = workedExampleRun(retryCount = 2).copy(cap = MicroDollars(6_000_000))

        val refusal = RunFailure.OverCap(mostItCanSpend = MicroDollars(22_800_000), cap = MicroDollars(6_000_000))

        assertEquals(Outcome.Failure(refusal), runCappedAtSixDollars.admit(prices))
    }

    @Test
    fun `a run whose sum equals its cap is admitted`() {
        val runCappedAtItsSum: RunPlan = workedExampleRun(retryCount = 2).copy(cap = MicroDollars(22_800_000))

        assertEquals(Outcome.Success(MicroDollars(22_800_000)), runCappedAtItsSum.admit(prices))
    }

    @Test
    fun `a run whose sum passes the largest count of micro-dollars is refused, never wrapped`() {
        val overflowingRun: RunPlan = workedExampleRun(retryCount = Int.MAX_VALUE - 1)
            .copy(exampleCount = Int.MAX_VALUE)

        assertEquals(Outcome.Failure(RunFailure.SpendOverflows), overflowingRun.admit(prices))
    }

    private fun workedExampleRun(retryCount: Int): RunPlan = RunPlan(
        exampleCount = 200,
        candidate = uncachedCall(model = OPUS, promptTokens = 2_000, maxOutputTokens = 1_000),
        judge = uncachedCall(model = SONNET, promptTokens = 2_500, maxOutputTokens = 500),
        retryCount = retryCount,
        cap = MicroDollars(30_000_000),
    )
}
