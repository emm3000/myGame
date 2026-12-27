package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReview

internal fun reviewCardOf(
    review: DueReview,
    listen: ReviewUiState.ListenState,
): ReviewUiState.ReviewCard = when (review) {
    is DueReview.Recognition -> ReviewUiState.ReviewCard.Recognition(
        wordId = review.wordId,
        word = review.word,
        frame = review.frame,
        choices = review.choices,
        chosen = null,
        openSpan = null,
        isShown = false,
        listen = listen,
    )
    is DueReview.Recall -> ReviewUiState.ReviewCard.Recall(
        wordId = review.wordId,
        gloss = review.gloss,
        gappedFrame = review.gappedFrame,
        typed = "",
        hint = null,
        openSpan = null,
        listen = listen,
    )
    is DueReview.Sentence -> ReviewUiState.ReviewCard.Sentence(
        wordId = review.wordId,
        gloss = review.gloss,
        gappedFrame = review.gappedFrame,
        typed = "",
        hint = null,
        openSpan = null,
        stage = review.comparison?.let(ReviewUiState.SentenceStage::Compared) ?: ReviewUiState.SentenceStage.Reading,
        listen = listen,
    )
}
