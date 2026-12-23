package com.emm.mygame.feature.learning.reviews.sitting

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameWayOn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewNavigation
import com.emm.mygame.feature.learning.reviews.ReviewUiState

private val wayOnBlock: MyGameSkeletonBlocks = MyGameSkeletonBlocks(listOf(MyGameSizes.action))

@Composable
internal fun EndWaysOn(
    end: ReviewUiState.NothingDue,
    onIntent: (ReviewIntent) -> Unit,
    navigation: ReviewNavigation,
    dealt: DealtReviews,
    modifier: Modifier = Modifier,
) {
    val onStart: () -> Unit = { onIntent(ReviewIntent.StartTapped) }
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        when (val wayOn: ReviewUiState.EndWayOn = end.wayOn) {
            ReviewUiState.EndWayOn.Reading -> WayOnBeingRead()
            is ReviewUiState.EndWayOn.Practice -> WayOn(
                label = chromeResource(R.string.review_practice),
                onClick = { navigation.onPracticeOpen(wayOn.words) },
            )
            is ReviewUiState.EndWayOn.GoOn -> WayOn(
                label = chromeResource(R.string.review_go_on),
                onClick = { navigation.onLessonOpen(wayOn.lesson) },
            )
            ReviewUiState.EndWayOn.StartReviews -> WayOn(
                label = chromeResource(R.string.review_start),
                onClick = { if (dealt == DealtReviews.AllDue) onStart() else navigation.onReviewsOpen() },
            )
            is ReviewUiState.EndWayOn.StudyLesson -> StudyWayOn(
                step = wayOn,
                isReviewDue = end.isReviewDue,
                onStudy = { onIntent(ReviewIntent.StudyTapped) },
            )
            ReviewUiState.EndWayOn.Home -> GoHomeWayOn(onHomeOpen = navigation.onHomeOpen)
        }
        if (end.isReviewDue) DueStart(wayOn = end.wayOn, onStart = onStart)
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
private fun DueStart(wayOn: ReviewUiState.EndWayOn, onStart: () -> Unit) {
    when (wayOn) {
        ReviewUiState.EndWayOn.StartReviews -> Unit
        is ReviewUiState.EndWayOn.StudyLesson ->
            WayOn(label = chromeResource(R.string.review_start), onClick = onStart)
        ReviewUiState.EndWayOn.Reading,
        is ReviewUiState.EndWayOn.Practice,
        is ReviewUiState.EndWayOn.GoOn,
        ReviewUiState.EndWayOn.Home,
        -> StartButton(onStart = onStart)
    }
}

@Composable
private fun StudyWayOn(
    step: ReviewUiState.EndWayOn.StudyLesson,
    isReviewDue: Boolean,
    onStudy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MyGameWayOn(
        label = chromeResource(R.string.review_study_lesson, "number" to step.number.toString()),
        isBusy = step.start == ReviewUiState.LessonStart.Waiting,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onStudy,
        modifier = modifier,
        isOutlined = isReviewDue,
        verdict = { step.start.reason()?.let { line: Int -> MyGameInlineAlert(message = fixedCopyResource(line)) } },
    )
}

@StringRes
private fun ReviewUiState.LessonStart.reason(): Int? = when (this) {
    ReviewUiState.LessonStart.Idle, ReviewUiState.LessonStart.Waiting -> null
    ReviewUiState.LessonStart.LessonNotFound -> R.string.review_study_not_found
    ReviewUiState.LessonStart.LessonAlreadyStudied -> R.string.review_study_already_studied
    ReviewUiState.LessonStart.Unreachable -> R.string.review_unreachable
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
