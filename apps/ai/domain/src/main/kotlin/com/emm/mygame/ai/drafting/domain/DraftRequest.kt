package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.ModelId

data class DraftRequest(val model: ModelId, val prompt: String, val parameters: DraftParameters) {
    init {
        require(prompt.isNotBlank()) { "A prompt is never blank" }
    }
}
