package com.emm.mygame.core.network.learning.words

import com.emm.mygame.core.model.account.PlayerLanguageReader
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.network.generated.apis.DefaultApi
import com.emm.mygame.core.network.generated.models.LearnerWords as WireLearnerWords
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.Response

internal class ApiLearnerWordsRepository(
    private val api: DefaultApi,
    private val languages: PlayerLanguageReader,
    private val ioDispatcher: CoroutineDispatcher,
) : LearnerWordsRepository {

    override suspend fun readWords(): LearnerWordsResult = withContext(ioDispatcher) {
        try {
            learnerWordsResultOf(api.wordsGet())
        } catch (expectedOutage: IOException) {
            LearnerWordsResult.Unreachable
        } catch (expectedMalformedBody: SerializationException) {
            LearnerWordsResult.Unreachable
        }
    }

    private fun learnerWordsResultOf(response: Response<WireLearnerWords>): LearnerWordsResult {
        if (!response.isSuccessful) return LearnerWordsResult.Unreachable
        val words: LearnerWords? = response.body()?.toLearnerWords(languages.scaffold.value)
        return if (words == null) LearnerWordsResult.Unreachable else LearnerWordsResult.Read(words)
    }
}
