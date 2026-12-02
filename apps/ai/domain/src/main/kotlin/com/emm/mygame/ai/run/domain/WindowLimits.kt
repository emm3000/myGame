package com.emm.mygame.ai.run.domain

data class WindowLimits(val requests: Limit, val tokens: Limit) {
    fun isPassedBy(count: RequestsAndTokens): Boolean =
        requests.isPassedBy(count.requests) || tokens.isPassedBy(count.tokens)
}
