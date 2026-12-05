package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestEnd
import tools.jackson.databind.JsonNode

data class GroqAnswer(
    val content: JsonNode,
    val servedModel: ModelId,
    val fingerprint: String?,
    val usage: RequestEnd,
    val promptTokens: Long?,
    val cachedTokens: Long?,
    val completionTokens: Long?,
)
