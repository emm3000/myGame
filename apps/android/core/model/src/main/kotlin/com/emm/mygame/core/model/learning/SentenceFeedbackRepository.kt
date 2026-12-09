package com.emm.mygame.core.model.learning

const val OWN_SENTENCE_MAX_LENGTH: Int = 200

interface SentenceFeedbackRepository {

    suspend fun check(word: WordId, sentence: String): SentenceFeedbackResult
}
