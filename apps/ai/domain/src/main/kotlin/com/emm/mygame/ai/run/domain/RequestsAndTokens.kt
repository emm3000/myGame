package com.emm.mygame.ai.run.domain

data class RequestsAndTokens(val requests: Long, val tokens: Long) {
    init {
        require(requests >= 0) { "A count of requests is never negative: $requests" }
        require(tokens >= 0) { "A count of tokens is never negative: $tokens" }
    }

    operator fun plus(other: RequestsAndTokens): RequestsAndTokens =
        RequestsAndTokens(requests = requests + other.requests, tokens = tokens + other.tokens)

    operator fun times(count: Long): RequestsAndTokens =
        RequestsAndTokens(requests = requests * count, tokens = tokens * count)

    fun leftUnder(cap: RequestsAndTokens): RequestsAndTokens = RequestsAndTokens(
        requests = (cap.requests - requests).coerceAtLeast(0),
        tokens = (cap.tokens - tokens).coerceAtLeast(0),
    )

    fun exceeds(other: RequestsAndTokens): Boolean = requests > other.requests || tokens > other.tokens
}
