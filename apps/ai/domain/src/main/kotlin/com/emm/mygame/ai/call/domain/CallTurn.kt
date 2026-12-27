package com.emm.mygame.ai.call.domain

data class CallTurn(
    val exchanges: List<Exchange>,
    val reply: String,
    val unsaid: List<CallPhrase>,
    val isLast: Boolean,
) {
    init {
        require(reply.isNotBlank()) { "A reply is never blank" }
    }
}
