package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.WordId
import kotlinx.coroutines.channels.Channel

class FakeSentenceFeedbackRepository : SentenceFeedbackRepository {

    private val results: Channel<SentenceFeedbackResult> = Channel(Channel.UNLIMITED)

    private val _checks: MutableList<Check> = mutableListOf()

    val checks: List<Check>
        get() = _checks.toList()

    fun answer(result: SentenceFeedbackResult) {
        results.trySend(result)
    }

    override suspend fun check(word: WordId, sentence: String): SentenceFeedbackResult {
        _checks += Check(word, sentence)
        return results.receive()
    }

    data class Check(val word: WordId, val sentence: String)
}
