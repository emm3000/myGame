package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.PromptBytes

data class FeedbackCandidate(val model: ModelId, val prompt: FeedbackPrompt, val parameters: ModelParameters) {
    fun requestOn(sentence: String): FeedbackRequest =
        FeedbackRequest(model = model, prompt = prompt.render(sentence), parameters = parameters)

    fun callOn(sentence: String): ModelCall = ModelCall(
        model = model,
        prompt = PromptBytes.of(prompt.render(sentence)),
        maxOutputTokens = parameters.maxCompletionTokens,
    )
}
