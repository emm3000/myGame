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
import com.emm.mygame.core.ui.LessonBar
import com.emm.mygame.core.ui.LessonPart
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.lessonTitleOf
import com.emm.mygame.feature.lessons.words.aloud.OutLoudPart

@Composable
internal fun LessonWordsScreen(
    state: LessonWordsUiState,
    onIntent: (LessonWordsIntent) -> Unit,
    onReviewsOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val part: LessonPart = partOf(state)
    val shownWord: WordId? = (state as? LessonWordsUiState.Open)?.word?.id
    val scroll: ScrollState = rememberSaveable(part, shownWord, saver = ScrollState.Saver) { ScrollState(initial = 0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding(),
    ) {
        LessonBar(part = part, filled = filledOf(state), onClose = onClose)
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = MyGameSpacing.step5)
                .padding(top = MyGameSpacing.step4, bottom = MyGameSpacing.step8),
        ) {
            MyGameSkeleton(
                isLoading = state == LessonWordsUiState.Loading,
                loadingLabel = chromeResource(R.string.lessons_loading).spoken,
                blocks = lessonWordsBlocks,
            ) {
                LessonWordsState(state = state, onIntent = onIntent)
            }
            LessonWordsWayOn(state = state, onIntent = onIntent, onReviewsOpen = onReviewsOpen, onClose = onClose)
        }
    }
}

private fun partOf(state: LessonWordsUiState): LessonPart = when (state) {
    LessonWordsUiState.Loading,
    LessonWordsUiState.Failed,
    LessonWordsUiState.NothingToRead,
    is LessonWordsUiState.Reading,
    -> LessonPart.Words
    is LessonWordsUiState.OutLoud -> LessonPart.OutLoud
}

private fun filledOf(state: LessonWordsUiState): Float = when (state) {
    LessonWordsUiState.Loading, LessonWordsUiState.Failed, LessonWordsUiState.NothingToRead -> 0f
    is LessonWordsUiState.Reading -> (state.index + 1).toFloat() / state.words.size
    is LessonWordsUiState.OutLoud ->
        (state.index + if (state.isSentenceShown) 1 else 0).toFloat() / state.words.size
}

@Composable
private fun LessonWordsState(
    state: LessonWordsUiState,
    onIntent: (LessonWordsIntent) -> Unit,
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
            WordPosition(reading = state)
            ReadingWordBlock(reading = state, onIntent = onIntent)
        }
        is LessonWordsUiState.OutLoud -> OutLoudPart(outLoud = state, onIntent = onIntent)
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
