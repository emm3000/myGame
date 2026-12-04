package com.emm.mygame.ai.drafting.domain

data class DraftParameters(
    val maxOutputTokens: Int,
    val thinkingLevel: ThinkingLevel,
    val seed: Long,
    val temperature: Double,
    val topP: Double,
) {
    init {
        require(maxOutputTokens > 0) { "An output cap is at least one token: $maxOutputTokens" }
    }
}
