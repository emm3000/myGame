package com.emm.mygame.feature.learning.tab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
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
                ReviewTabUiState.Failed -> MyGameErrorBanner(
                    message = fixedCopyResource(R.string.review_unreachable),
                    actionLabel = chromeResource(R.string.review_retry),
                    onAction = { onIntent(ReviewTabIntent.RetryTapped) },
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
    var tallestDrawn: Int by remember { mutableIntStateOf(0) }
    val heldHeight: Dp = with(LocalDensity.current) { tallestDrawn.toDp() }
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
        modifier = modifier
            .heightIn(min = heldHeight)
            .onSizeChanged { drawn: IntSize -> tallestDrawn = maxOf(tallestDrawn, drawn.height) },
    ) {
        ReviewsCard(reviews = content.reviews, navigation = navigation)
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
