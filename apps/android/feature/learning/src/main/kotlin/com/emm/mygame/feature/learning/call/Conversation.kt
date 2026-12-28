package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult

internal class Conversation(val call: CallId, private val exchanges: List<CallExchange>, val isOver: Boolean) {

    val hasExchanges: Boolean
        get() = exchanges.isNotEmpty()

    fun nextReply(text: String): CallReply = CallReply(turn = exchanges.size + 1, text = text, exchanges = exchanges)

    fun after(reply: String, answer: CallReplyResult.LineArrived): Conversation = Conversation(
        call = call,
        exchanges = exchanges + CallExchange(reply = reply, line = answer.line),
        isOver = answer.isLast,
    )
}
