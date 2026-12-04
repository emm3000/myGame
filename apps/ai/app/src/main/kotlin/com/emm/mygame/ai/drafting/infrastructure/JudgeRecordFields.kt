package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode

internal const val JUDGE_STEP: String = "judge"

internal fun judgeParametersNodeOf(json: JsonMapper, parameters: ModelParameters): ObjectNode = json.createObjectNode()
    .put("maxCompletionTokens", parameters.maxCompletionTokens)
    .put("reasoningEffort", parameters.reasoningEffort.name.lowercase())
    .put("seed", parameters.seed)
    .put("temperature", parameters.temperature)
    .put("topP", parameters.topP)
