package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintResult

internal fun ReviewUiState.Reviewing.withHintAnswer(answer: ReviewHintResult): ReviewUiState.Reviewing =
    when (answer) {
        is ReviewHintResult.Hinted ->
            copy(card = card.withHint(answer.hint), step = ReviewUiState.ReviewStep.Answering)
        is ReviewHintResult.Refused -> copy(step = ReviewUiState.ReviewStep.Refused(answer.refusal))
        ReviewHintResult.Unreachable -> copy(step = ReviewUiState.ReviewStep.Unreachable)
    }

private fun ReviewUiState.ReviewCard.withHint(hint: ReviewHint): ReviewUiState.ReviewCard = when (this) {
    is ReviewUiState.ReviewCard.Recognition -> this
    is ReviewUiState.ReviewCard.Recall -> copy(hint = hint)
    is ReviewUiState.ReviewCard.Sentence -> copy(hint = hint)
}
