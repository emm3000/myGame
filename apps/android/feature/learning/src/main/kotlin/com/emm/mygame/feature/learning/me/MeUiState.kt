package com.emm.mygame.feature.learning.me

import com.emm.mygame.feature.learning.words.LearnedWord
import com.emm.mygame.feature.learning.words.WordGroup

sealed interface MeUiState {

    data object Loading : MeUiState

    data object Failed : MeUiState

    data class Content(
        val learnedLast: List<LearnedWord>,
        val counts: List<WordCount>,
        val hasFailedRead: Boolean,
    ) : MeUiState

    data class WordCount(val group: WordGroup, val count: Int)
}
