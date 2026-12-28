package com.emm.mygame.core.model.learning.call

const val REPLY_MAX_LENGTH: Int = 300

data class CallReply(val turn: Int, val text: String, val exchanges: List<CallExchange>) {

    override fun toString(): String = "CallReply(turn=$turn)"
}
