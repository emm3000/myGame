package com.emm.mygame.feature.learning.reviews.sitting

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameNeverShorter
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameWayOn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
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
    val isStartFilled: Boolean = end.isStartFilled()
    MyGameNeverShorter(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3)) {
            key(end.wayOn == ReviewUiState.EndWayOn.Reading) {
                MyGameNeverShorter {
                    FirstWayOn(
                        end = end,
                        isStartFilled = isStartFilled,
                        onIntent = onIntent,
                        navigation = navigation,
                        dealt = dealt,
                    )
                }
            }
            if (end.wayOn != ReviewUiState.EndWayOn.Home) {
                MyGameOutlinedDoor(label = chromeResource(R.string.review_go_home), onClick = navigation.onHomeOpen)
            }
            if (end.isReviewDue && end.wayOn != ReviewUiState.EndWayOn.StartReviews) {
                WayOn(
                    label = chromeResource(R.string.review_start),
                    onClick = { onIntent(ReviewIntent.StartTapped) },
                    isOutlined = !isStartFilled,
                )
            }
            if (end.isTalkOffered) {
                MyGameTextLink(
                    label = fixedLabel(R.string.review_tab_talk_open),
                    onClick = { onIntent(ReviewIntent.TalkTapped) },
                )
            }
        }
    }
}

@Composable
private fun FirstWayOn(
    end: ReviewUiState.NothingDue,
    isStartFilled: Boolean,
    onIntent: (ReviewIntent) -> Unit,
    navigation: ReviewNavigation,
    dealt: DealtReviews,
    modifier: Modifier = Modifier,
) {
    when (val wayOn: ReviewUiState.EndWayOn = end.wayOn) {
        ReviewUiState.EndWayOn.Reading -> WayOnBeingRead(modifier = modifier)
        is ReviewUiState.EndWayOn.Practice -> WayOn(
            label = chromeResource(R.string.review_practice),
            onClick = { navigation.onPracticeOpen(wayOn.words) },
            modifier = modifier,
        )
        is ReviewUiState.EndWayOn.GoOn -> WayOn(
            label = chromeResource(R.string.review_go_on),
            onClick = { navigation.onLessonOpen(wayOn.lesson) },
            modifier = modifier,
        )
        ReviewUiState.EndWayOn.StartReviews -> WayOn(
            label = chromeResource(R.string.review_start),
            onClick = {
                if (dealt == DealtReviews.AllDue) onIntent(ReviewIntent.StartTapped) else navigation.onReviewsOpen()
            },
            modifier = modifier,
        )
        is ReviewUiState.EndWayOn.StudyLesson -> StudyWayOn(
            step = wayOn,
            isOutlined = isStartFilled,
            onStudy = { onIntent(ReviewIntent.StudyTapped) },
            modifier = modifier,
        )
        ReviewUiState.EndWayOn.Home ->
            GoHomeWayOn(onHomeOpen = navigation.onHomeOpen, modifier = modifier, isOutlined = isStartFilled)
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
