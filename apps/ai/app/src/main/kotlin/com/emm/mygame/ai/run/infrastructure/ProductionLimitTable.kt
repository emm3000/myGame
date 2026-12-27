package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.WindowLimits

val productionLimitTable: LimitTable = LimitTable(
    models = mapOf(
        ModelId("openai/gpt-oss-120b") to ModelLimits(
            vendor = Vendor("Groq"),
            perMinute = WindowLimits(requests = Limit.Of(count = 10), tokens = Limit.Of(count = 8_000)),
            perDay = WindowLimits(requests = Limit.Of(count = 100), tokens = Limit.Of(count = 200_000)),
            bytesPerToken = BytesPerToken.Measured(bytes = 2),
        ),
        ModelId("openai/gpt-oss-20b") to ModelLimits(
            vendor = Vendor("Groq"),
            perMinute = WindowLimits(requests = Limit.Of(count = 10), tokens = Limit.Of(count = 8_000)),
            perDay = WindowLimits(requests = Limit.Of(count = 100), tokens = Limit.Of(count = 200_000)),
            bytesPerToken = BytesPerToken.Unmeasured,
        ),
        ModelId("gemini-4-hydrogen") to ModelLimits(
            vendor = Vendor("Google"),
            perMinute = WindowLimits(requests = Limit.Of(count = 5), tokens = Limit.Of(count = 250_000)),
            perDay = WindowLimits(requests = Limit.Of(count = 20), tokens = Limit.None),
            bytesPerToken = BytesPerToken.Unmeasured,
        ),
    ),
)
