package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.voice.ListenButton
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState

@Composable
internal fun SentenceListen(
    listen: ReviewUiState.ListenState,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListenButton(
        canListen = listen.canListen,
        isSounding = listen.isSounding,
        busyDescription = chromeResource(R.string.review_waiting),
        onListen = { onIntent(ReviewIntent.ListenTapped) },
        modifier = modifier,
    )
}
