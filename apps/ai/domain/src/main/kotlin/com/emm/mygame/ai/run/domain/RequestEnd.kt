package com.emm.mygame.ai.run.domain

sealed interface RequestEnd {
    data class WithUsage(val tokens: Long) : RequestEnd {
        init {
            require(tokens >= 0) { "A usage is never negative: $tokens" }
        }
    }

    data object NoUsage : RequestEnd
}
