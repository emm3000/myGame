package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.PromptBytes

data class CallCandidate(val model: ModelId, val prompt: CallPrompt, val parameters: ModelParameters) {
    fun requestOn(turn: CallTurn): CallRequest =
        CallRequest(model = model, prompt = prompt.render(turn), parameters = parameters)

    fun callOn(turn: CallTurn): ModelCall = ModelCall(
        model = model,
        prompt = PromptBytes.of(prompt.render(turn)),
        maxOutputTokens = parameters.maxCompletionTokens,
    )
}
