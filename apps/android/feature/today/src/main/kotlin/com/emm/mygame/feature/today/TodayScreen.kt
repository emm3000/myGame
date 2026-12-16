package com.emm.mygame.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.navigation.MyGameTabHeader
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameTitleLine
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun TodayScreen(
    state: TodayUiState,
    onIntent: (TodayIntent) -> Unit,
    navigation: TodayNavigation,
    modifier: Modifier = Modifier,
    ring: @Composable () -> Unit = {},
    placement: @Composable () -> Unit = {},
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
        MyGameTabHeader(title = chromeResource(R.string.today_title), ring = ring)
        MyGameSkeleton(
            isLoading = state == TodayUiState.Loading,
            loadingLabel = chromeResource(R.string.today_loading).spoken,
            blocks = todayBlocks,
        ) {
            TodayState(state = state, onIntent = onIntent, navigation = navigation, placement = placement)
        }
    }
}

@Composable
private fun TodayState(
    state: TodayUiState,
    onIntent: (TodayIntent) -> Unit,
    navigation: TodayNavigation,
    placement: @Composable () -> Unit,
) {
    when (state) {
        TodayUiState.Loading -> Unit
        TodayUiState.Failed -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.today_refusal_unexpected),
            actionLabel = chromeResource(R.string.today_try_again),
            onAction = { onIntent(TodayIntent.RetryTapped) },
        )
        is TodayUiState.Content ->
            TodayContent(content = state, onIntent = onIntent, navigation = navigation, placement = placement)
    }
}

@Composable
private fun TodayContent(
    content: TodayUiState.Content,
    onIntent: (TodayIntent) -> Unit,
    navigation: TodayNavigation,
    placement: @Composable () -> Unit,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6)) {
        TodayFirstCard(
            card = content.first,
            eyebrow = copy.eyebrowOf(content.eyebrow),
            start = content.start,
            onAct = { onIntent.actOn(content.first, navigation) },
        )
        content.town?.let { town: TodayUiState.TownRows ->
            town.whatHappened?.let { news: TodayUiState.WhatHappened ->
                TodayWhatHappened(whatHappened = news, onIntent = onIntent, onNewsOpen = navigation.onNewsOpen)
            }
            town.work?.let { work: TodayUiState.RunningWork -> InProgress(work = work, copy = copy) }
        }
        TodayCanDo(town = content.town, onIntent = onIntent, placement = placement)
        content.keepGoing?.let { offered: TodayUiState.KeepGoing ->
            TodayKeepGoing(keepGoing = offered, onIntent = onIntent, onTextOpen = navigation.onTextOpen)
        }
        content.town?.takeIf { town: TodayUiState.TownRows -> town.locked.isNotEmpty() }
            ?.let { town: TodayUiState.TownRows -> TodayLocked(town = town, onIntent = onIntent) }
    }
}

@Composable
private fun InProgress(work: TodayUiState.RunningWork, copy: PlayerCopy) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2)) {
        MyGameSectionTitle(label = fixedLabel(copy.fixedCopy(R.string.today_in_progress)))
        WorkRow(title = copy.workTitleOf(work), status = copy.workTimeOf(work))
    }
}

@Composable
private fun WorkRow(title: MyGameLabel, status: MyGameLabel) {
    MyGameSunkenCard {
        MyGameTitleLine(title = title, status = status, modifier = Modifier.fillMaxWidth())
    }
}

private fun ((TodayIntent) -> Unit).actOn(card: TodayUiState.FirstCard, navigation: TodayNavigation) {
    when (card) {
        is TodayUiState.FirstCard.Study -> invoke(TodayIntent.StudyTapped(card.lesson))
        is TodayUiState.FirstCard.Reviews -> card.readFirst?.let(navigation.onLessonOpen) ?: navigation.onReviewsOpen()
        is TodayUiState.FirstCard.CaughtUp -> Unit
    }
}

private val todayBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.placeCard, MyGameSizes.action, MyGameSizes.control, MyGameSizes.control),
)
