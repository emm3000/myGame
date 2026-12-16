package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.texts.TextRepository
import com.emm.mygame.core.model.learning.texts.TextResult
import kotlinx.coroutines.channels.Channel

class FakeTextRepository : TextRepository {

    private val answers: Channel<TextResult> = Channel(Channel.UNLIMITED)

    private val _reads: MutableList<TextId> = mutableListOf()

    val reads: List<TextId>
        get() = _reads.toList()

    fun answerText(result: TextResult) {
        answers.trySend(result)
    }

    override suspend fun readText(text: TextId): TextResult {
        _reads += text
        return answers.receive()
    }
}
