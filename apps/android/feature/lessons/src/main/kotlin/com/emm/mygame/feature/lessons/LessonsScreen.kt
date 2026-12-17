package com.emm.mygame.feature.lessons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId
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
    val isTopScrolled: Boolean = state is LessonsUiState.Content && isShortOfRoom()
    val header: @Composable () -> Unit = {
        MyGameTabHeader(
            title = chromeResource(R.string.lessons_title),
            ring = ring,
            modifier = Modifier.padding(bottom = MyGameSpacing.step4),
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .padding(start = MyGameSpacing.step4, end = MyGameSpacing.step4, top = MyGameSpacing.step4),
    ) {
        if (!isTopScrolled) header()
        MyGameSkeleton(
            isLoading = state == LessonsUiState.Loading,
            loadingLabel = chromeResource(R.string.lessons_loading).spoken,
            blocks = lessonsBlocks,
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            when (state) {
                LessonsUiState.Loading -> Unit
                LessonsUiState.Failed -> MyGameErrorBanner(
                    message = fixedCopyResource(R.string.lessons_refusal_unexpected),
                    actionLabel = chromeResource(R.string.lessons_try_again),
                    onAction = { onIntent(LessonsIntent.RetryTapped) },
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
                is LessonsUiState.Content -> LessonsPath(
                    content = state,
                    onIntent = onIntent,
                    onLessonOpen = onLessonOpen,
                    onTextOpen = onTextOpen,
                    onReviewsOpen = onReviewsOpen,
                    header = header,
                    placement = placement,
                )
            }
        }
    }
}

private val lessonsBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(
        MyGameSizes.control,
        MyGameSizes.control,
        MyGameSizes.placeCard,
        MyGameSizes.control,
        MyGameSizes.control,
    ),
)
