package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.PromptId

data class ServedAnswer(
    val feedback: SentenceFeedback,
    val model: ModelId,
    val prompt: PromptId,
    val servedModel: ModelId,
    val promptTokens: Long,
    val cachedTokens: Long,
    val completionTokens: Long,
)
