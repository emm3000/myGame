package com.emm.mygame.feature.learning.reviews

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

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
    val isAwaitingGrade: Boolean = state.isAwaitingGrade
    return rememberSaveable(
        Triple(reviewing?.card?.wordId, reviewing?.walked, stage),
        saver = if (isAwaitingGrade) scrollKeptAtTheEnd else ScrollState.Saver,
    ) {
        ScrollState(initial = if (isAwaitingGrade) PAGE_END else PAGE_TOP)
    }
}

internal val ReviewUiState.isAwaitingGrade: Boolean
    get() {
        if (this !is ReviewUiState.Reviewing || isRated) return false
        return (card as? ReviewUiState.ReviewCard.Sentence)?.stage is ReviewUiState.SentenceStage.Compared
    }

internal fun Modifier.followingItsEnd(scroll: ScrollState): Modifier =
    layout { page: Measurable, constraints: Constraints ->
        val wasAtItsEnd: Boolean = Snapshot.withoutReadObservation { !scroll.canScrollForward }
        val measured: Placeable = page.measure(constraints)
        if (wasAtItsEnd) Snapshot.withoutReadObservation { scroll.moveToItsEnd() }
        layout(measured.width, measured.height) { measured.place(x = 0, y = 0) }
    }

private fun ScrollState.moveToItsEnd() {
    dispatchRawDelta((maxValue - value).toFloat())
}
