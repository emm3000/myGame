package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

private const val PAGE_TOP: Int = 0

private const val PAGE_END: Int = Int.MAX_VALUE

private val scrollKeptAtTheEnd: Saver<ScrollState, Int> = Saver(
    save = { scroll: ScrollState -> if (scroll.canScrollForward) scroll.value else PAGE_END },
    restore = { saved: Int -> ScrollState(initial = saved) },
)

@Composable
internal fun rememberReviewScroll(state: ReviewUiState): ScrollState {
    val reviewing: ReviewUiState.Reviewing? = state as? ReviewUiState.Reviewing
    val stage: ReviewUiState.SentenceStage? = (reviewing?.card as? ReviewUiState.ReviewCard.Sentence)?.stage
    val isCompared: Boolean = stage is ReviewUiState.SentenceStage.Compared
    return rememberSaveable(
        Triple(reviewing?.card?.wordId, reviewing?.walked, stage),
        saver = if (isCompared) scrollKeptAtTheEnd else ScrollState.Saver,
    ) {
        ScrollState(initial = if (isCompared) PAGE_END else PAGE_TOP)
    }
}
