package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import kotlinx.coroutines.channels.Channel

class FakeLearnerWordsRepository : LearnerWordsRepository {

    private val answers: Channel<LearnerWordsResult> = Channel(Channel.UNLIMITED)

    var readCount: Int = 0
        private set

    fun answerWords(result: LearnerWordsResult) {
        answers.trySend(result)
    }

    override suspend fun readWords(): LearnerWordsResult {
        readCount += 1
        return answers.receive()
    }
}
