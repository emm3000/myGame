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
        val attemptsPerCall: Int = 1 + retryCount
        return Outcome.Success((candidateCost.value + judgeCost.value) * exampleCount * attemptsPerCall)
    }

    fun admit(prices: PriceTable): Outcome<MicroDollars> {
        val sum: Outcome<MicroDollars> = mostItCanSpend(prices)
        if (sum !is Outcome.Success) return sum
        if (sum.value > cap) return Outcome.Failure(RunFailure.OverCap(mostItCanSpend = sum.value, cap = cap))
        return sum
    }
}
