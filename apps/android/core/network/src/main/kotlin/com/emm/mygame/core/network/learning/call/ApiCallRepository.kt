package com.emm.mygame.core.network.learning.call

import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.CallRepository
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.models.AnsweredCall
import com.emm.mygame.core.network.generated.models.CallOffer
import com.emm.mygame.core.network.generated.models.CallProgress
import com.emm.mygame.core.network.platform.wireRefusal
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal class ApiCallRepository(
    private val api: DefaultApi,
    private val ioDispatcher: CoroutineDispatcher,
) : CallRepository {

    override suspend fun readOffer(): CallOfferResult =
        reached(whenUnreachable = CallOfferResult.Unreachable) { offeredOrRefused(api.callsOfferGet()) }

    override suspend fun answer(): CallAnswerResult =
        reached(whenUnreachable = CallAnswerResult.Unreachable) { answeredOrRefused(api.callsPost()) }

    override suspend fun send(call: CallId, reply: CallReply): CallReplyResult =
        reached(whenUnreachable = CallReplyResult.Unreachable) {
            lineOrRefused(api.callsCallIdRepliesPost(UUID.fromString(call.value), reply.toCallReplyRequest()))
        }

    private suspend fun <T> reached(whenUnreachable: T, request: suspend () -> T?): T = withContext(ioDispatcher) {
        try {
            request() ?: whenUnreachable
        } catch (expectedOutage: IOException) {
            whenUnreachable
        } catch (expectedMalformedBody: SerializationException) {
            whenUnreachable
        }
    }

    private fun offeredOrRefused(response: Response<CallOffer>): CallOfferResult? {
        if (response.isSuccessful) return response.body()?.toOffered()
        return response.wireRefusal()?.toCallRefusal()?.let(CallOfferResult::Refused)
    }

    private fun answeredOrRefused(response: Response<AnsweredCall>): CallAnswerResult? {
        if (response.isSuccessful) return response.body()?.toAnswered()
        return response.wireRefusal()?.toCallRefusal()?.let(CallAnswerResult::Refused)
    }

    private fun lineOrRefused(response: Response<CallProgress>): CallReplyResult? {
        if (response.isSuccessful) return response.body()?.toLineArrived()
        return response.wireRefusal()?.toCallReplyResult()
    }
}
