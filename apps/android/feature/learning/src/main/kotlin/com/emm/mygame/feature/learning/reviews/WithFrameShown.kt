package com.emm.mygame.feature.learning.reviews

internal fun ReviewUiState.ReviewCard.withFrameShown(): ReviewUiState.ReviewCard = when (this) {
    is ReviewUiState.ReviewCard.Recognition -> copy(isShown = true)
    is ReviewUiState.ReviewCard.Recall -> this
}
