package com.emm.mygame.feature.learning.wordlist

import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.words.LearnerWords

sealed interface WordListUiState {

    data object Loading : WordListUiState

    data object Failed : WordListUiState

    data class Content(val words: List<ListedWord>, val keptCount: Int, val listen: Listen) : WordListUiState

    data class ListedWord(
        val id: WordId,
        val word: String,
        val meaning: LearnerWords.Meaning,
        val sentence: List<KeepGoingSpan>,
    )

    data class Listen(val canListen: Boolean, val sounding: WordId?)
}
