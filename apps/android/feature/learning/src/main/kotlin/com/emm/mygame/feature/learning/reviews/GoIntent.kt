package com.emm.mygame.feature.learning.reviews

internal fun ReviewUiState.Reviewing.goIntent(): ReviewIntent = when {
    isRated -> ReviewIntent.NextTapped
    (card as? ReviewUiState.ReviewCard.Sentence)?.stage == ReviewUiState.SentenceStage.Reading ->
        ReviewIntent.WriteTapped
    else -> ReviewIntent.CheckTapped
}
