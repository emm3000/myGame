package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelParameters

data class CallRequest(val model: ModelId, val prompt: String, val parameters: ModelParameters) {
    init {
        require(prompt.isNotBlank()) { "A prompt is never blank" }
    }
}
