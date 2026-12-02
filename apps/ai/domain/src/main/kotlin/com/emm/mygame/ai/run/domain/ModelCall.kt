package com.emm.mygame.ai.run.domain

data class ModelCall(val model: ModelId, val prompt: PromptBytes, val maxOutputTokens: Int) {
    init {
        require(maxOutputTokens > 0) { "An output cap is at least one token: $maxOutputTokens" }
    }
}
