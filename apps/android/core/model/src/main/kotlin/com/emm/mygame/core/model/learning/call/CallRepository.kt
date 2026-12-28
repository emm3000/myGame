package com.emm.mygame.core.model.learning.call

interface CallRepository {

    suspend fun readOffer(): CallOfferResult

    suspend fun answer(): CallAnswerResult

    suspend fun send(call: CallId, reply: CallReply): CallReplyResult
}
