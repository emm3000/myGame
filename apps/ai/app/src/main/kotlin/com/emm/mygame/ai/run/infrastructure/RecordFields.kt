package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import tools.jackson.databind.node.ObjectNode

internal fun ObjectNode.putParameters(parameters: ModelParameters): ObjectNode {
    putObject("parameters")
        .put("maxCompletionTokens", parameters.maxCompletionTokens)
        .put("reasoningEffort", namesByReasoningEffort.getValue(parameters.reasoningEffort))
        .put("seed", parameters.seed)
        .put("temperature", parameters.temperature)
        .put("topP", parameters.topP)
    return this
}

internal fun ObjectNode.putCount(field: String, count: RequestsAndTokens): ObjectNode {
    putObject(field).put("requests", count.requests).put("tokens", count.tokens)
    return this
}
