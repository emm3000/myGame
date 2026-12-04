package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.run.domain.ModelId
import tools.jackson.databind.node.ObjectNode

data class GroqChatRequest(
    val model: ModelId,
    val prompt: String,
    val parameters: ModelParameters,
    val schemaName: String,
    val schema: ObjectNode,
)
