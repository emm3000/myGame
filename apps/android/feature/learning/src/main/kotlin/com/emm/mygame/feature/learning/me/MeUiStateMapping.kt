package com.emm.mygame.feature.learning.me

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.words.LearnedWord

internal fun LearnerWords.toMe(): MeUiState.Content = MeUiState.Content(
    learnedLast = learnedLast.map { word: LearnerWords.Word -> LearnedWord(word.word, sentence = word.sentence) },
    counts = MeUiState.WordGroup.entries
        .map { group: MeUiState.WordGroup -> MeUiState.WordCount(group, count = countOf(group)) }
        .filter { counted: MeUiState.WordCount -> counted.count > 0 },
)

private fun LearnerWords.countOf(group: MeUiState.WordGroup): Int = when (group) {
    MeUiState.WordGroup.ToWorkOn -> toWorkOn.size + toWorkOnKeptCount
    MeUiState.WordGroup.CanRead -> sentIn(WordStanding.Recall) + keptCounts.recall
    MeUiState.WordGroup.CanName -> sentIn(WordStanding.Hold) + keptCounts.hold
    MeUiState.WordGroup.Learned -> sentIn(WordStanding.Retained) + keptCounts.retained
}

private fun LearnerWords.sentIn(standing: WordStanding): Int =
    words.count { word: LearnerWords.Word -> word.standing == standing }
