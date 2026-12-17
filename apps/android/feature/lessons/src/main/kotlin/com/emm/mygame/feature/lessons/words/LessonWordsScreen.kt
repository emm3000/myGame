package com.emm.mygame.feature.lessons.words

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.lessonTitleOf

@Composable
internal fun LessonWordsScreen(
    state: LessonWordsUiState,
    onIntent: (LessonWordsIntent) -> Unit,
    onWayOn: (LessonWordsUiState.WayOn) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownWord: WordId? = (state as? LessonWordsUiState.Reading)?.word?.id
    val scroll: ScrollState = rememberSaveable(shownWord, saver = ScrollState.Saver) { ScrollState(initial = 0) }
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(scroll)
            .padding(horizontal = MyGameSpacing.step5, vertical = MyGameSpacing.step8),
    ) {
        MyGameSkeleton(
            isLoading = state == LessonWordsUiState.Loading,
            loadingLabel = chromeResource(R.string.lessons_loading).spoken,
            blocks = lessonWordsBlocks,
        ) {
            LessonWordsState(state = state, onIntent = onIntent, onWayOn = onWayOn)
        }
        LessonWordsWayOn(state = state, onIntent = onIntent, onWayOn = onWayOn, onDone = onDone)
    }
}

@Composable
private fun LessonWordsState(
    state: LessonWordsUiState,
    onIntent: (LessonWordsIntent) -> Unit,
    onWayOn: (LessonWordsUiState.WayOn) -> Unit,
) {
    when (state) {
        LessonWordsUiState.Loading -> Unit
        LessonWordsUiState.Failed -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.lessons_refusal_unexpected),
            actionLabel = chromeResource(R.string.lessons_try_again),
            onAction = { onIntent(LessonWordsIntent.RetryTapped) },
        )
        LessonWordsUiState.NothingToRead -> NothingToRead()
        is LessonWordsUiState.Reading -> {
            LessonHeader(reading = state)
            WordProgress(reading = state)
            ReadingWordBlock(reading = state, onIntent = onIntent)
            WordActions(reading = state, onWayOn = onWayOn)
        }
    }
}

private val lessonWordsBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.action),
)

@Composable
private fun NothingToRead(modifier: Modifier = Modifier) {
    MyGameCard(modifier = modifier) {
        MyGameText(
            label = chromeResource(R.string.lessons_lesson_nothing_to_read),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.padding(vertical = MyGameSpacing.step4),
        )
    }
}

@Composable
private fun LessonHeader(reading: LessonWordsUiState.Reading, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        MyGameText(
            label = rememberPlayerCopy().lessonTitleOf(reading.number),
            style = MyGameTypography.title,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        MyGameText(
            text = englishTextOf(reading.theme),
            style = MyGameTypography.reading,
            color = MyGameTheme.colors.ink,
        )
    }
}
