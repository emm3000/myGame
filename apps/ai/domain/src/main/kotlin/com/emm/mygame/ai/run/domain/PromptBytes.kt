package com.emm.mygame.ai.run.domain

@JvmInline
value class PromptBytes(val count: Int) {
    init {
        require(count > 0) { "A prompt holds at least one byte: $count" }
    }

    companion object {
        fun of(prompt: String): PromptBytes = PromptBytes(prompt.encodeToByteArray().size)
    }
}
