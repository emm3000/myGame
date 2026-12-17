package com.emm.mygame.feature.learning.me

import com.emm.mygame.feature.learning.words.LearnedWord

sealed interface MeUiState {

    data object Loading : MeUiState

    data object Failed : MeUiState

    data class Content(val learnedLast: List<LearnedWord>, val counts: List<WordCount>) : MeUiState

    data class WordCount(val group: WordGroup, val count: Int)

    enum class WordGroup {
        ToWorkOn,
        CanRead,
        CanName,
        Learned,
    }
}
