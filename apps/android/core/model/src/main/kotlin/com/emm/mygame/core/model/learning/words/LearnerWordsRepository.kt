package com.emm.mygame.core.model.learning.words

interface LearnerWordsRepository {

    suspend fun readWords(): LearnerWordsResult
}
