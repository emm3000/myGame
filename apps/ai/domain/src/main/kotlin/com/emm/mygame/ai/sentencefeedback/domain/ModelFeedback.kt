package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestEnd

data class ModelFeedback(
    val feedback: SentenceFeedback,
    val servedModel: ModelId,
    val usage: RequestEnd,
    val promptTokens: Long?,
    val cachedTokens: Long?,
    val completionTokens: Long?,
)
