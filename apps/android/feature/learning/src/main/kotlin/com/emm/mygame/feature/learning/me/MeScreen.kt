package com.emm.mygame.feature.learning.me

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
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameNeverShorter
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.feature.learning.R

@Composable
internal fun MeScreen(
    state: MeUiState,
    onIntent: (MeIntent) -> Unit,
    navigation: MeNavigation,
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
        MyGameTabHeader(
            title = chromeResource(R.string.me_title),
            end = {
                MyGameTextLink(label = fixedCopyResource(R.string.me_settings), onClick = navigation.onSettingsOpen)
            },
        )
        MyGameSkeleton(
            isLoading = state == MeUiState.Loading,
            loadingLabel = chromeResource(R.string.me_loading).spoken,
            blocks = meBlocks,
        ) {
            when (state) {
                MeUiState.Loading -> Unit
                MeUiState.Failed -> FailedRead(onIntent = onIntent)
                is MeUiState.Content -> MeContent(content = state, onIntent = onIntent, navigation = navigation)
            }
        }
    }
}

@Composable
private fun MeContent(
    content: MeUiState.Content,
    onIntent: (MeIntent) -> Unit,
    navigation: MeNavigation,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6), modifier = modifier) {
        if (content.lastRead != MeUiState.LastRead.Answered) {
            ReadAgain(isReading = content.lastRead == MeUiState.LastRead.Reading, onIntent = onIntent)
        }
        if (content.learnedLast.isNotEmpty()) LearnedLast(content = content)
        YourWords(content = content, onHomeOpen = navigation.onHomeOpen, onListOpen = navigation.onListOpen)
    }
}

@Composable
private fun ReadAgain(isReading: Boolean, onIntent: (MeIntent) -> Unit, modifier: Modifier = Modifier) {
    MyGameNeverShorter(modifier = modifier) {
        MyGameSkeleton(
            isLoading = isReading,
            loadingLabel = chromeResource(R.string.me_loading).spoken,
            blocks = readAgainBlocks,
        ) {
            FailedRead(onIntent = onIntent)
        }
    }
}

@Composable
private fun FailedRead(onIntent: (MeIntent) -> Unit, modifier: Modifier = Modifier) {
    MyGameErrorBanner(
        message = fixedCopyResource(R.string.review_unreachable),
        actionLabel = chromeResource(R.string.review_retry),
        onAction = { onIntent(MeIntent.RetryTapped) },
        modifier = modifier,
    )
}

private val meBlocks: MyGameSkeletonBlocks =
    MyGameSkeletonBlocks(listOf(MyGameSizes.placeCard, MyGameSizes.placeCard))

private val readAgainBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(listOf(MyGameSizes.control))
