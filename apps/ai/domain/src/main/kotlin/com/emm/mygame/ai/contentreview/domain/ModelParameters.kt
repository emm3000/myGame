package com.emm.mygame.ai.contentreview.domain

data class ModelParameters(
    val maxCompletionTokens: Int,
    val reasoningEffort: ReasoningEffort,
    val seed: Long,
    val temperature: Double,
    val topP: Double,
) {
    init {
        require(maxCompletionTokens > 0) { "An output cap is at least one token: $maxCompletionTokens" }
    }
}
