package com.emm.mygame.ai.run.domain

@JvmInline
value class PromptId(val value: String) {
    init {
        require(value.isNotBlank()) { "A prompt id is never blank" }
    }
}
