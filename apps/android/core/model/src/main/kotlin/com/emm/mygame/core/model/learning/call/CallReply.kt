package com.emm.mygame.core.model.learning.call

data class CallReply(val turn: Int, val text: String, val exchanges: List<CallExchange>)
