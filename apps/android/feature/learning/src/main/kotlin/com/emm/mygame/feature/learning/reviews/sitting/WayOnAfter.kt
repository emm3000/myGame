package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.ReviewUiState

internal fun wayOnAfter(sitting: Sitting, words: EndAnswer<LearnerWords>): ReviewUiState.EndWayOn {
    if (sitting.missed.isEmpty()) return ReviewUiState.EndWayOn.Home
    if (words == EndAnswer.Awaited) return ReviewUiState.EndWayOn.Reading
    val practiced: List<WordId> = sitting.missed.filter { word: WordId -> shownWordOf(word, words) != null }
    if (practiced.isEmpty()) return ReviewUiState.EndWayOn.Home
    return ReviewUiState.EndWayOn.Practice(practiced)
}
