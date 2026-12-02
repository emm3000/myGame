package com.emm.mygame.ai.run.domain

data class RunPlan(
    val exampleCount: Int,
    val candidate: ModelCall,
    val judge: ModelCall,
    val retryCount: Int,
    val cap: MicroDollars,
) {
    init {
        require(exampleCount > 0) { "A run reads at least one example: $exampleCount" }
        require(retryCount >= 0) { "A retry count is never negative: $retryCount" }
    }

    fun mostItCanSpend(prices: PriceTable): Outcome<MicroDollars> {
        val candidateCost: Outcome<MicroDollars> = prices.costOf(candidate)
        if (candidateCost !is Outcome.Success) return candidateCost
        val judgeCost: Outcome<MicroDollars> = prices.costOf(judge)
        if (judgeCost !is Outcome.Success) return judgeCost
        val attemptsPerCall: Long = retryCount + 1L
        val sum: MicroDollars? = candidateCost.value.plusOrNull(judgeCost.value)
            ?.timesOrNull(exampleCount.toLong())
            ?.timesOrNull(attemptsPerCall)
        return if (sum == null) Outcome.Failure(RunFailure.SpendOverflows) else Outcome.Success(sum)
    }

    fun admit(prices: PriceTable): Outcome<MicroDollars> {
        val sum: Outcome<MicroDollars> = mostItCanSpend(prices)
        if (sum !is Outcome.Success) return sum
        if (sum.value > cap) return Outcome.Failure(RunFailure.OverCap(mostItCanSpend = sum.value, cap = cap))
        return sum
    }
}
