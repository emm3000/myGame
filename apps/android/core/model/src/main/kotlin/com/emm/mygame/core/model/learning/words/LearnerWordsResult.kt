package com.emm.mygame.core.model.learning.words

sealed interface LearnerWordsResult {

    data class Read(val words: LearnerWords) : LearnerWordsResult

    data object Unreachable : LearnerWordsResult
}
