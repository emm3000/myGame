package com.emm.mygame.feature.learning.reviews.sentence

import com.emm.mygame.feature.learning.reviews.ReviewUiState

internal fun ReviewUiState.Reviewing.turnedTo(stage: ReviewUiState.SentenceStage): ReviewUiState.Reviewing {
    val turned: ReviewUiState.ReviewCard =
        (card as? ReviewUiState.ReviewCard.Sentence)?.copy(stage = stage) ?: card
    return copy(card = turned, step = ReviewUiState.ReviewStep.Answering)
}
