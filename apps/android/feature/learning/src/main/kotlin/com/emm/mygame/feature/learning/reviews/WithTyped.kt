package com.emm.mygame.feature.learning.reviews

internal fun ReviewUiState.ReviewCard.withTyped(typed: String): ReviewUiState.ReviewCard = when (this) {
    is ReviewUiState.ReviewCard.Recognition -> this
    is ReviewUiState.ReviewCard.Recall -> copy(typed = typed)
    is ReviewUiState.ReviewCard.Sentence -> copy(typed = typed)
}
