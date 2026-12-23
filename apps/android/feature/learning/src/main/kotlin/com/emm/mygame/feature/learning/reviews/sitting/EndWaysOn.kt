package com.emm.mygame.feature.learning.reviews.sitting

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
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
    val isStartFilled: Boolean = end.isStartFilled()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        HeldAtPracticeHeight(isPractice = end.wayOn is ReviewUiState.EndWayOn.Practice) {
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
                    isOutlined = isStartFilled,
                    onStudy = { onIntent(ReviewIntent.StudyTapped) },
                )
                ReviewUiState.EndWayOn.Home ->
                    GoHomeWayOn(onHomeOpen = navigation.onHomeOpen, isOutlined = isStartFilled)
            }
        }
        if (end.wayOn != ReviewUiState.EndWayOn.Home) {
            MyGameOutlinedDoor(label = chromeResource(R.string.review_go_home), onClick = navigation.onHomeOpen)
        }
        if (end.isReviewDue && end.wayOn != ReviewUiState.EndWayOn.StartReviews) {
            WayOn(label = chromeResource(R.string.review_start), onClick = onStart, isOutlined = !isStartFilled)
        }
    }
}

@Composable
private fun HeldAtPracticeHeight(
    isPractice: Boolean,
    modifier: Modifier = Modifier,
    wayOn: @Composable () -> Unit,
) {
    val practiceHeight: MutableIntState = remember { mutableIntStateOf(0) }
    val heldHeight: Dp = with(LocalDensity.current) { practiceHeight.intValue.toDp() }
    Box(
        modifier = modifier
            .onSizeChanged { drawn: IntSize -> if (isPractice) practiceHeight.intValue = drawn.height }
            .heightIn(min = if (isPractice) Dp.Unspecified else heldHeight),
    ) {
        wayOn()
    }
}

private fun ReviewUiState.NothingDue.isStartFilled(): Boolean = when (wayOn) {
    is ReviewUiState.EndWayOn.Practice, is ReviewUiState.EndWayOn.GoOn -> false
    ReviewUiState.EndWayOn.StartReviews -> true
    ReviewUiState.EndWayOn.Reading,
    is ReviewUiState.EndWayOn.StudyLesson,
    ReviewUiState.EndWayOn.Home,
    -> isReviewDue
}

@Composable
internal fun GoHomeWayOn(onHomeOpen: () -> Unit, modifier: Modifier = Modifier, isOutlined: Boolean = false) {
    WayOn(
        label = chromeResource(R.string.review_go_home),
        onClick = onHomeOpen,
        modifier = modifier,
        isOutlined = isOutlined,
    )
}

@Composable
private fun StudyWayOn(
    step: ReviewUiState.EndWayOn.StudyLesson,
    isOutlined: Boolean,
    onStudy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MyGameWayOn(
        label = chromeResource(R.string.review_study_lesson, "number" to step.number.toString()),
        isBusy = step.start == ReviewUiState.LessonStart.Waiting,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onStudy,
        modifier = modifier,
        isOutlined = isOutlined,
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
private fun WayOn(
    label: MyGameLabel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOutlined: Boolean = false,
) {
    MyGameWayOn(
        label = label,
        isBusy = false,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onClick,
        modifier = modifier,
        isOutlined = isOutlined,
    )
}
