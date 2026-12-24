package com.emm.mygame.feature.learning.me

import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.words.LearnedWord
import com.emm.mygame.feature.learning.words.WordGroup
import com.emm.mygame.feature.learning.words.keptIn
import com.emm.mygame.feature.learning.words.wordsIn

internal fun LearnerWords.toMe(): MeUiState.Content = MeUiState.Content(
    learnedLast = learnedLast.map { word: LearnerWords.Word -> LearnedWord(word.word, sentence = word.sentence) },
    counts = WordGroup.entries
        .map { group: WordGroup -> MeUiState.WordCount(group, count = wordsIn(group).size + keptIn(group)) }
        .filter { counted: MeUiState.WordCount -> counted.count > 0 },
    lastRead = MeUiState.LastRead.Answered,
)
