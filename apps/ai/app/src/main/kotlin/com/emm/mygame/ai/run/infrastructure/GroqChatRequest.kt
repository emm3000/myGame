package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.ModelParameters
import tools.jackson.databind.node.ObjectNode

data class GroqChatRequest(
    val model: ModelId,
    val prompt: String,
    val parameters: ModelParameters,
    val schemaName: String,
    val schema: ObjectNode,
    val limits: ModelLimits,
)
