package com.emm.mygame.feature.learning.reviews

internal fun ReviewUiState.Reviewing.withTyped(typed: String): ReviewUiState.Reviewing =
    if (isWritable) copy(card = card.withTyped(typed)) else this

private fun ReviewUiState.ReviewCard.withTyped(typed: String): ReviewUiState.ReviewCard = when (this) {
    is ReviewUiState.ReviewCard.Recognition -> this
    is ReviewUiState.ReviewCard.Recall -> copy(typed = typed)
    is ReviewUiState.ReviewCard.Sentence -> copy(typed = typed)
}
