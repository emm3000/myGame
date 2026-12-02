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

    fun plusOrNull(other: RequestsAndTokens): RequestsAndTokens? {
        val requestsPlusOther: Long = requests.plusOrNull(other.requests) ?: return null
        val tokensPlusOther: Long = tokens.plusOrNull(other.tokens) ?: return null
        return RequestsAndTokens(requests = requestsPlusOther, tokens = tokensPlusOther)
    }

    fun leftUnder(cap: RequestsAndTokens): RequestsAndTokens = RequestsAndTokens(
        requests = (cap.requests - requests).coerceAtLeast(0),
        tokens = (cap.tokens - tokens).coerceAtLeast(0),
    )

    fun exceeds(other: RequestsAndTokens): Boolean = requests > other.requests || tokens > other.tokens
}

private fun Long.plusOrNull(other: Long): Long? = if (this > Long.MAX_VALUE - other) null else this + other

private fun Long.timesOrNull(count: Long): Long? =
    if (count > 0 && this > Long.MAX_VALUE / count) null else this * count
