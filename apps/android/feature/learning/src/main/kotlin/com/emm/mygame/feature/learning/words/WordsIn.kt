package com.emm.mygame.feature.learning.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.words.LearnerWords

internal fun LearnerWords.wordsIn(group: WordGroup): List<LearnerWords.Word> = when (group) {
    WordGroup.ToWorkOn -> toWorkOn.map(LearnerWords.WordToWorkOn::word)
    WordGroup.CanRead -> sentIn(WordStanding.Recall)
    WordGroup.CanName -> sentIn(WordStanding.Hold)
    WordGroup.Learned -> sentIn(WordStanding.Retained)
}

private fun LearnerWords.sentIn(standing: WordStanding): List<LearnerWords.Word> =
    words.filter { word: LearnerWords.Word -> word.standing == standing }
