package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.ReasoningEffort

fun verdictRequest(model: ModelId): VerdictRequest = VerdictRequest(
    model = model,
    prompt = "Mark the frame: Can you ___ me a hand with these boxes?",
    parameters = ModelParameters(
        maxCompletionTokens = 400,
        reasoningEffort = ReasoningEffort.Low,
        seed = 7,
        temperature = 0.0,
        topP = 1.0,
    ),
)
