package com.emm.mygame.core.network.learning.texts

import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.texts.OpenText
import com.emm.mygame.core.model.learning.texts.TextRepository
import com.emm.mygame.core.model.learning.texts.TextResult
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.models.FrameSpan as WireFrameSpan
import com.emm.mygame.core.network.generated.models.OpenText as WireOpenText
import com.emm.mygame.core.network.learning.toFrameSpans
import java.io.IOException
import java.net.HttpURLConnection
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal class ApiTextRepository(
    private val api: DefaultApi,
    private val ioDispatcher: CoroutineDispatcher,
) : TextRepository {

    override suspend fun readText(text: TextId): TextResult = withContext(ioDispatcher) {
        try {
            textResultOf(api.textsTextIdGet(textId = text.value))
        } catch (expectedOutage: IOException) {
            TextResult.Unreachable
        } catch (expectedMalformedBody: SerializationException) {
            TextResult.Unreachable
        }
    }
}

private fun textResultOf(response: Response<WireOpenText>): TextResult {
    if (response.isSuccessful) {
        val text: WireOpenText = response.body() ?: return TextResult.Unreachable
        return TextResult.Read(text.toOpenText())
    }
    val isNotOpen: Boolean = response.code() == HttpURLConnection.HTTP_NOT_FOUND
    return if (isNotOpen) TextResult.NotOpen else TextResult.Unreachable
}

private fun WireOpenText.toOpenText(): OpenText = OpenText(
    id = TextId(id),
    title = title,
    sentences = sentences.map { sentence: List<WireFrameSpan> -> sentence.toFrameSpans() },
)
