package com.emm.mygame.ai.run.domain

data class ModelPrice(val standard: TokenPrices, val longPrompt: LongPromptTier?) {
    fun pricesFor(promptTokens: Int): TokenPrices {
        val longPrompt: LongPromptTier = longPrompt ?: return standard
        return if (promptTokens > longPrompt.abovePromptTokens) longPrompt.prices else standard
    }
}
