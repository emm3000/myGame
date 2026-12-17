package com.emm.mygame.feature.lessons

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource

@Composable
internal fun LessonsScreen(
    state: LessonsUiState,
    onIntent: (LessonsIntent) -> Unit,
    onLessonOpen: (LessonId) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    modifier: Modifier = Modifier,
    placement: @Composable () -> Unit = {},
    ring: @Composable () -> Unit = {},
) {
    val scroll: ScrollState = rememberScrollState()
    val selected: LessonId? = (state as? LessonsUiState.Content)?.selected
    LaunchedEffect(selected) {
        if (selected != null) scroll.animateScrollTo(0)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(scroll)
            .padding(
                start = MyGameSpacing.step4,
                end = MyGameSpacing.step4,
                top = MyGameSpacing.step4,
                bottom = MyGameSpacing.step8,
            ),
    ) {
        MyGameTabHeader(title = chromeResource(R.string.lessons_title), ring = ring)
        MyGameSkeleton(
            isLoading = state == LessonsUiState.Loading,
            loadingLabel = chromeResource(R.string.lessons_loading).spoken,
            blocks = lessonsBlocks,
        ) {
            LessonsState(
                state = state,
                onIntent = onIntent,
                onLessonOpen = onLessonOpen,
                onTextOpen = onTextOpen,
                onReviewsOpen = onReviewsOpen,
                placement = placement,
            )
        }
    }
}

@Composable
private fun LessonsState(
    state: LessonsUiState,
    onIntent: (LessonsIntent) -> Unit,
    onLessonOpen: (LessonId) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    placement: @Composable () -> Unit,
) {
    when (state) {
        LessonsUiState.Loading -> Unit
        LessonsUiState.Failed -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.lessons_refusal_unexpected),
            actionLabel = chromeResource(R.string.lessons_try_again),
            onAction = { onIntent(LessonsIntent.RetryTapped) },
        )
        is LessonsUiState.Content -> LessonsContent(
            content = state,
            onIntent = onIntent,
            onLessonOpen = onLessonOpen,
            onTextOpen = onTextOpen,
            onReviewsOpen = onReviewsOpen,
            placement = placement,
        )
    }
}

private val lessonsBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(
        MyGameSizes.control,
        MyGameSizes.placeCard,
        MyGameSizes.action,
        MyGameSizes.thumbnail,
        MyGameSizes.thumbnail,
    ),
)

@Composable
private fun LessonsContent(
    content: LessonsUiState.Content,
    onIntent: (LessonsIntent) -> Unit,
    onLessonOpen: (LessonId) -> Unit,
    onTextOpen: (TextId) -> Unit,
    onReviewsOpen: () -> Unit,
    placement: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6), modifier = modifier) {
        content.shown?.let { card: LessonsUiState.LessonCard ->
            ShownLesson(card = card, start = content.start, onIntent = onIntent)
        }
        ReviewsRow(line = content.reviews, onLessonOpen = onLessonOpen, onReviewsOpen = onReviewsOpen)
        placement()
        LessonRows(content = content, onIntent = onIntent)
        TextRows(content = content, onTextOpen = onTextOpen)
        BandLines(content = content)
    }
}

@Composable
private fun BandLines(content: LessonsUiState.Content, modifier: Modifier = Modifier) {
    if (content.bandLines.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2), modifier = modifier) {
        content.bandLines.forEach { line: LearnerSnapshot.BandLine ->
            MyGameText(
                text = fixedCopyResource(
                    R.string.lessons_band_line,
                    "band" to line.band.number.toString(),
                    "count" to line.count.toString(),
                    "total" to line.total.toString(),
                ),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
        }
    }
}
