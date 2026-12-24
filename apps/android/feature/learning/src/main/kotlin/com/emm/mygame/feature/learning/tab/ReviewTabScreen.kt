package com.emm.mygame.feature.learning.tab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameNeverShorter
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R

@Composable
internal fun ReviewTabScreen(
    state: ReviewTabUiState,
    onIntent: (ReviewTabIntent) -> Unit,
    navigation: ReviewTabNavigation,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = MyGameSpacing.step4,
                end = MyGameSpacing.step4,
                top = MyGameSpacing.step4,
                bottom = MyGameSpacing.step8,
            ),
    ) {
        MyGameTabHeader(title = chromeResource(R.string.review_tab_title))
        MyGameSkeleton(
            isLoading = state == ReviewTabUiState.Loading,
            loadingLabel = chromeResource(R.string.review_loading).spoken,
            blocks = reviewTabBlocks,
        ) {
            when (state) {
                ReviewTabUiState.Loading -> Unit
                ReviewTabUiState.Failed -> FailedReview(
                    onRetry = { onIntent(ReviewTabIntent.RetryTapped) },
                    onTalkOpen = navigation.onTalkOpen,
                )
                is ReviewTabUiState.Content ->
                    ReviewTabContent(content = state, onIntent = onIntent, navigation = navigation)
            }
        }
    }
}

@Composable
private fun ReviewTabContent(
    content: ReviewTabUiState.Content,
    onIntent: (ReviewTabIntent) -> Unit,
    navigation: ReviewTabNavigation,
    modifier: Modifier = Modifier,
) {
    MyGameNeverShorter(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
            modifier = Modifier.revealWhenOutOfView(key = content.toWorkOn == null),
        ) {
            ReviewsCard(reviews = content.reviews, navigation = navigation)
            TalkOffer(onOpen = navigation.onTalkOpen)
            content.toWorkOn?.let { toWorkOn: ReviewTabUiState.ToWorkOn ->
                WordsToWorkOn(
                    toWorkOn = toWorkOn,
                    isMainAction = content.reviews !is ReviewTabUiState.Reviews.Due,
                    onPracticeOpen = navigation.onPracticeOpen,
                    onRetry = { onIntent(ReviewTabIntent.RetryTapped) },
                )
            }
            if (content.texts.isNotEmpty()) OpenTexts(content = content, onTextOpen = navigation.onTextOpen)
        }
    }
}

@Composable
private fun FailedReview(onRetry: () -> Unit, onTalkOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6), modifier = modifier) {
        MyGameErrorBanner(
            message = fixedCopyResource(R.string.review_unreachable),
            actionLabel = chromeResource(R.string.review_retry),
            onAction = onRetry,
        )
        TalkOffer(onOpen = onTalkOpen)
    }
}

@Composable
private fun OpenTexts(
    content: ReviewTabUiState.Content,
    onTextOpen: (TextId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.review_tab_texts))
        content.texts.forEach { row: ReviewTabUiState.TextRow ->
            MyGameOutlinedDoor(
                label = MyGameLabel(text = row.title, translation = null),
                labelLineOf = ::englishTextOf,
                onClick = { onTextOpen(row.text) },
            )
        }
    }
}

private val reviewTabBlocks: MyGameSkeletonBlocks =
    MyGameSkeletonBlocks(listOf(MyGameSizes.placeCard, MyGameSizes.control, MyGameSizes.control))
