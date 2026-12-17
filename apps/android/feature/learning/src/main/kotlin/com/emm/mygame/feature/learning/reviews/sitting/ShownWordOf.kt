package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.feature.learning.reviews.ReviewUiState

internal fun shownWordOf(word: WordId, sent: EndAnswer<LearnerWords>): ReviewUiState.ShownWord? {
    val read: LearnerWords = (sent as? EndAnswer.Arrived)?.read ?: return null
    val listed: LearnerWords.Word = read.words.firstOrNull { listed: LearnerWords.Word -> listed.id == word }
        ?: return null
    return ReviewUiState.ShownWord(meaning = listed.meaning, sentence = listed.sentence)
}
