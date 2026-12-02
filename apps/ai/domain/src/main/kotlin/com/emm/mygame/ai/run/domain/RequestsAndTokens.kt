package com.emm.mygame.ai.run.domain

data class RequestsAndTokens(val requests: Long, val tokens: Long) {
    init {
        require(requests >= 0) { "A count of requests is never negative: $requests" }
        require(tokens >= 0) { "A count of tokens is never negative: $tokens" }
    }

    fun timesOrNull(count: Long): RequestsAndTokens? {
        val requestsTimesCount: Long = requests.timesOrNull(count) ?: return null
        val tokensTimesCount: Long = tokens.timesOrNull(count) ?: return null
        return RequestsAndTokens(requests = requestsTimesCount, tokens = tokensTimesCount)
    }

    fun exceeds(other: RequestsAndTokens): Boolean = requests > other.requests || tokens > other.tokens
}

private fun Long.timesOrNull(count: Long): Long? =
    if (count > 0 && this > Long.MAX_VALUE / count) null else this * count
