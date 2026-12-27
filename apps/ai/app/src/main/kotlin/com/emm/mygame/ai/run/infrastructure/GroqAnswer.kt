package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.TokenUsage
import tools.jackson.databind.JsonNode

data class GroqAnswer(
    val content: JsonNode,
    val servedModel: ModelId,
    val fingerprint: String?,
    val usage: TokenUsage,
    val promptTokens: Long?,
    val cachedTokens: Long?,
    val completionTokens: Long?,
    val requestsLeft: Long?,
)
