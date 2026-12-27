package com.emm.mygame.ai.call.domain

data class Exchange(val reply: String, val line: String) {
    init {
        require(reply.isNotBlank()) { "A reply is never blank" }
        require(line.isNotBlank()) { "A caller's line is never blank" }
    }
}
