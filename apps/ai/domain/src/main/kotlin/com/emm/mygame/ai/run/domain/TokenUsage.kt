package com.emm.mygame.ai.run.domain

sealed interface TokenUsage {
    data class WithUsage(val tokens: Long) : TokenUsage {
        init {
            require(tokens >= 0) { "A usage is never negative: $tokens" }
        }
    }

    data object NoUsage : TokenUsage
}
