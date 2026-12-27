package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.TokenUsage

data class ModelLine(
    val line: String,
    val servedModel: ModelId,
    override val usage: TokenUsage,
    val promptTokens: Long?,
    val cachedTokens: Long?,
    val completionTokens: Long?,
    val requestsLeft: Long?,
) : ModelAnswer
