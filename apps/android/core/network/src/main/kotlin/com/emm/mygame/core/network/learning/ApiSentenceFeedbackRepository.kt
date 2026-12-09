package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.models.SentenceFeedback
import com.emm.mygame.core.network.generated.models.SentenceFeedbackRequest
import com.emm.mygame.core.network.platform.WireRefusal
import com.emm.mygame.core.network.platform.wireRefusal
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal class ApiSentenceFeedbackRepository(
    private val api: DefaultApi,
    private val ioDispatcher: CoroutineDispatcher,
) : SentenceFeedbackRepository {

    override suspend fun check(word: WordId, sentence: String): SentenceFeedbackResult = withContext(ioDispatcher) {
        try {
            val request: SentenceFeedbackRequest = SentenceFeedbackRequest(wordId = word.value, sentence = sentence)
            answeredOrRefused(api.sentenceFeedbackPost(request))
        } catch (expectedOutage: IOException) {
            SentenceFeedbackResult.Unavailable
        } catch (expectedMalformedBody: SerializationException) {
            SentenceFeedbackResult.Unavailable
        }
    }

    private fun answeredOrRefused(response: Response<SentenceFeedback>): SentenceFeedbackResult {
        if (response.isSuccessful) {
            return response.body()?.toSentenceFeedbackResult() ?: SentenceFeedbackResult.Unavailable
        }
        val refusal: WireRefusal = response.wireRefusal() ?: return SentenceFeedbackResult.Unavailable
        return refusal.toSentenceFeedbackResult()
    }
}
