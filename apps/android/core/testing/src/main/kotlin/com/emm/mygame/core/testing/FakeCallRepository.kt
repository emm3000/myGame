package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.CallRepository
import kotlinx.coroutines.channels.Channel

class FakeCallRepository : CallRepository {

    private val offers: Channel<CallOfferResult> = Channel(Channel.UNLIMITED)

    private val calls: Channel<CallAnswerResult> = Channel(Channel.UNLIMITED)

    private val lines: Channel<CallReplyResult> = Channel(Channel.UNLIMITED)

    private val _replies: MutableList<Pair<CallId, CallReply>> = mutableListOf()

    var offerReadCount: Int = 0
        private set

    var answerCount: Int = 0
        private set

    val replies: List<Pair<CallId, CallReply>>
        get() = _replies.toList()

    fun answerOffer(result: CallOfferResult) {
        offers.trySend(result)
    }

    fun answerCall(result: CallAnswerResult) {
        calls.trySend(result)
    }

    fun answerReply(result: CallReplyResult) {
        lines.trySend(result)
    }

    override suspend fun readOffer(): CallOfferResult {
        offerReadCount += 1
        return offers.receive()
    }

    override suspend fun answer(): CallAnswerResult {
        answerCount += 1
        return calls.receive()
    }

    override suspend fun send(call: CallId, reply: CallReply): CallReplyResult {
        _replies += call to reply
        return lines.receive()
    }
}
