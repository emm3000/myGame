package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding

data class PathCounts(val held: Int, val read: Int, val reviewed: Int, val learned: Int)

fun pathCountsOf(standings: List<WordStanding>): PathCounts {
    val past: (WordStanding) -> Int = { step: WordStanding ->
        standings.count { standing: WordStanding -> standing > step }
    }
    return PathCounts(
        held = past(WordStanding.NotStarted),
        read = past(WordStanding.Recognize),
        reviewed = past(WordStanding.Recall),
        learned = past(WordStanding.Hold),
    )
}
