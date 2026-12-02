package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PriceTableTest {
    private val prices: PriceTable = datedPrices()

    @Test
    fun `a call is priced at its whole prompt and its max_tokens of output`() {
        val opusCall: ModelCall = uncachedCall(model = OPUS, promptTokens = 2_000, maxOutputTokens = 1_000)

        assertEquals(Outcome.Success(MicroDollars(28_000)), prices.costOf(opusCall))
    }

    @Test
    fun `a cost is a whole number of micro-dollars, rounded up`() {
        val haikuCallWorthSixTenths: ModelCall = uncachedCall(model = HAIKU, promptTokens = 1, maxOutputTokens = 1)

        assertEquals(Outcome.Success(MicroDollars(1)), prices.costOf(haikuCallWorthSixTenths))
    }

    @Test
    fun `a Claude Haiku prompt of 100 001 tokens takes the upper tier for input and output`() {
        val longHaikuCall: ModelCall = uncachedCall(model = HAIKU, promptTokens = 100_001, maxOutputTokens = 1_000)

        assertEquals(Outcome.Success(MicroDollars(52_501)), prices.costOf(longHaikuCall))
    }

    @Test
    fun `a Claude Haiku prompt of 100 000 tokens takes the lower tier`() {
        val lowerTierCall: ModelCall = uncachedCall(model = HAIKU, promptTokens = 100_000, maxOutputTokens = 1_000)

        assertEquals(Outcome.Success(MicroDollars(10_500)), prices.costOf(lowerTierCall))
    }

    @Test
    fun `an input cached for five minutes is priced at its cache write of one and a quarter times the base price`() {
        val cachingOpusCall: ModelCall = uncachedCall(model = OPUS, promptTokens = 2_000, maxOutputTokens = 1_000)
            .copy(caching = PromptCaching.FIVE_MINUTE_WRITE)

        assertEquals(Outcome.Success(MicroDollars(30_000)), prices.costOf(cachingOpusCall))
    }

    @Test
    fun `an input cached for one hour is priced at its cache write of twice the base price`() {
        val cachingOpusCall: ModelCall = uncachedCall(model = OPUS, promptTokens = 2_000, maxOutputTokens = 1_000)
            .copy(caching = PromptCaching.ONE_HOUR_WRITE)

        assertEquals(Outcome.Success(MicroDollars(36_000)), prices.costOf(cachingOpusCall))
    }

    @Test
    fun `a model absent from the dated price table is refused`() {
        val unpricedCall: ModelCall = uncachedCall(model = UNPRICED, promptTokens = 2_000, maxOutputTokens = 1_000)

        assertEquals(Outcome.Failure(RunFailure.ModelNotPriced(UNPRICED)), prices.costOf(unpricedCall))
    }
}
