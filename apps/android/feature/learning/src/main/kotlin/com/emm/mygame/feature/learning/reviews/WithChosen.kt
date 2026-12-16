package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.placement.ChoiceId

internal fun ReviewUiState.Reviewing.withChosen(choice: ChoiceId): ReviewUiState.Reviewing {
    val recognition: ReviewUiState.ReviewCard.Recognition =
        card as? ReviewUiState.ReviewCard.Recognition ?: return this
    return copy(card = recognition.copy(chosen = choice))
}
