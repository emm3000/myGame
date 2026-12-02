package com.emm.mygame.ai.run.domain

import java.time.LocalDate

private const val TOKENS_PER_MILLION: Long = 1_000_000

data class PriceTable(val pricedOn: LocalDate, val models: Map<ModelId, ModelPrice>) {
    fun costOf(call: ModelCall): Outcome<MicroDollars> {
        val price: ModelPrice = models[call.model] ?: return Outcome.Failure(RunFailure.ModelNotPriced(call.model))
        val prices: TokenPrices = price.pricesFor(call.promptTokens)
        val caching: PromptCaching = call.caching
        val inputScaled: Long =
            call.promptTokens * prices.inputPerMillionTokens.value * caching.inputMultiplierNumerator
        val outputScaled: Long =
            call.maxOutputTokens * prices.outputPerMillionTokens.value * caching.inputMultiplierDenominator
        val scale: Long = TOKENS_PER_MILLION * caching.inputMultiplierDenominator
        return Outcome.Success(MicroDollars((inputScaled + outputScaled).dividedRoundingUp(scale)))
    }
}

private fun Long.dividedRoundingUp(divisor: Long): Long = (this + divisor - 1) / divisor
