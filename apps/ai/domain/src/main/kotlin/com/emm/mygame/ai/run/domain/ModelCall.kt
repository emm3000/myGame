package com.emm.mygame.ai.run.domain

data class ModelCall(
    val model: ModelId,
    val promptTokens: Int,
    val maxOutputTokens: Int,
    val caching: PromptCaching,
) {
    init {
        require(promptTokens > 0) { "A prompt holds at least one token: $promptTokens" }
        require(maxOutputTokens > 0) { "max_tokens is at least one: $maxOutputTokens" }
    }
}
