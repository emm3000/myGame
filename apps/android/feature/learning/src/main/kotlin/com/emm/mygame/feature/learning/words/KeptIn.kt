package com.emm.mygame.feature.learning.words

import com.emm.mygame.core.model.learning.words.LearnerWords

internal fun LearnerWords.keptIn(group: WordGroup): Int = when (group) {
    WordGroup.ToWorkOn -> toWorkOnKeptCount
    WordGroup.CanRead -> keptCounts.recall
    WordGroup.CanName -> keptCounts.hold
    WordGroup.Learned -> keptCounts.retained
}
