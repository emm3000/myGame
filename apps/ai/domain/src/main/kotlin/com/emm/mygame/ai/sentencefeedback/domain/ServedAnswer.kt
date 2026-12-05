package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId

data class ServedAnswer(
    val feedback: SentenceFeedback,
    val model: ModelId,
    val prompt: PromptId,
    val servedModel: ModelId,
    val promptTokens: Long,
    val cachedTokens: Long,
    val completionTokens: Long,
)
