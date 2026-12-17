package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameWayOn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewNavigation
import com.emm.mygame.feature.learning.reviews.ReviewUiState

private val wayOnBlock: MyGameSkeletonBlocks = MyGameSkeletonBlocks(listOf(MyGameSizes.action))

@Composable
internal fun EndWaysOn(
    end: ReviewUiState.NothingDue,
    onIntent: (ReviewIntent) -> Unit,
    navigation: ReviewNavigation,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        when (val wayOn: ReviewUiState.EndWayOn = end.wayOn) {
            ReviewUiState.EndWayOn.Reading -> WayOnBeingRead()
            is ReviewUiState.EndWayOn.Practice -> WayOn(
                label = chromeResource(R.string.review_practice),
                onClick = { navigation.onPracticeOpen(wayOn.words) },
            )
            ReviewUiState.EndWayOn.Home -> GoHomeWayOn(onHomeOpen = navigation.onHomeOpen)
        }
        if (end.isReviewDue) StartButton(onStart = { onIntent(ReviewIntent.StartTapped) })
        if (end.wayOn != ReviewUiState.EndWayOn.Home) {
            MyGameOutlinedDoor(label = chromeResource(R.string.review_go_home), onClick = navigation.onHomeOpen)
        }
    }
}

@Composable
internal fun GoHomeWayOn(onHomeOpen: () -> Unit, modifier: Modifier = Modifier) {
    WayOn(label = chromeResource(R.string.review_go_home), onClick = onHomeOpen, modifier = modifier)
}

@Composable
private fun WayOnBeingRead(modifier: Modifier = Modifier) {
    MyGameSkeleton(
        isLoading = true,
        loadingLabel = chromeResource(R.string.review_loading).spoken,
        blocks = wayOnBlock,
        modifier = modifier,
    ) {}
}

@Composable
private fun StartButton(onStart: () -> Unit) {
    MyGameGoOutlinedButton(
        label = chromeResource(R.string.review_start),
        isBusy = false,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onStart,
    )
}

@Composable
private fun WayOn(label: MyGameLabel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MyGameWayOn(
        label = label,
        isBusy = false,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onClick,
        modifier = modifier,
    )
}
