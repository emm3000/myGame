package com.emm.mygame.ai.run.domain

import java.time.LocalDate

val OPUS: ModelId = ModelId("claude-opus-5-5")
val SONNET: ModelId = ModelId("claude-sonnet-5-5")
val HAIKU: ModelId = ModelId("claude-haiku-5-5")
val UNPRICED: ModelId = ModelId("claude-unpriced")

fun datedPrices(): PriceTable = PriceTable(
    pricedOn = LocalDate.of(2026, 12, 1),
    models = mapOf(
        OPUS to ModelPrice(standard = perMillionTokens(input = 4_000_000, output = 20_000_000), longPrompt = null),
        SONNET to ModelPrice(standard = perMillionTokens(input = 2_000_000, output = 10_000_000), longPrompt = null),
        HAIKU to ModelPrice(
            standard = perMillionTokens(input = 100_000, output = 500_000),
            longPrompt = LongPromptTier(
                abovePromptTokens = 100_000,
                prices = perMillionTokens(input = 500_000, output = 2_500_000),
            ),
        ),
    ),
)

fun uncachedCall(model: ModelId, promptTokens: Int, maxOutputTokens: Int): ModelCall =
    ModelCall(
        model = model,
        promptTokens = promptTokens,
        maxOutputTokens = maxOutputTokens,
        caching = PromptCaching.NONE,
    )

private fun perMillionTokens(input: Long, output: Long): TokenPrices =
    TokenPrices(inputPerMillionTokens = MicroDollars(input), outputPerMillionTokens = MicroDollars(output))
