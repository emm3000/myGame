package com.emm.mygame.feature.learning.wordlist

import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.words.WordGroup
import com.emm.mygame.feature.learning.words.keptIn
import com.emm.mygame.feature.learning.words.wordsIn

internal fun LearnerWords.listOf(group: WordGroup, listen: WordListUiState.Listen): WordListUiState.Content =
    WordListUiState.Content(words = wordsIn(group).map(::listedWordOf), keptCount = keptIn(group), listen = listen)

private fun listedWordOf(word: LearnerWords.Word): WordListUiState.ListedWord = WordListUiState.ListedWord(
    id = word.id,
    word = word.word,
    meaning = word.meaning,
    sentence = word.sentence,
)
