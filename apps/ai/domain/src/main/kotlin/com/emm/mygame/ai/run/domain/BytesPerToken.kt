package com.emm.mygame.ai.run.domain

sealed interface BytesPerToken {
    fun tokensIn(prompt: PromptBytes): Long

    data object Unmeasured : BytesPerToken {
        override fun tokensIn(prompt: PromptBytes): Long = prompt.count.toLong()
    }

    data class Measured(val bytes: Int) : BytesPerToken {
        init {
            require(bytes > 0) { "A token holds at least one byte: $bytes" }
        }

        override fun tokensIn(prompt: PromptBytes): Long =
            prompt.count.toLong() / bytes + if (prompt.count % bytes == 0) 0 else 1
    }
}
