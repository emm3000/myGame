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
import com.emm.mygame.core.designsystem.text.MyGameLabel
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
import com.emm.mygame.core.ui.keptCountLineOf
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.lessonTitleOf
import com.emm.mygame.feature.lessons.words.aloud.OutLoudPart

@Composable
internal fun LessonWordsScreen(
    state: LessonWordsUiState,
    visit: LessonVisit,
    onIntent: (LessonWordsIntent) -> Unit,
    onReviewsOpen: () -> Unit,
    onHomeOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val part: LessonPart = if (state is LessonWordsUiState.OutLoud) LessonPart.OutLoud else visit.firstPart
    val shownWord: WordId? = (state as? LessonWordsUiState.Open)?.word?.id
    val scroll: ScrollState = rememberSaveable(part, shownWord, saver = ScrollState.Saver) { ScrollState(initial = 0) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding(),
    ) {
        LessonBar(
            part = part,
            filled = filledOf(state),
            onClose = onClose,
            firstPart = visit.firstPart,
            lastPart = visit.lastPart,
        )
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
                blocks = if (visit.firstPart == LessonPart.OutLoud) outLoudBlocks else wordBlocks,
            ) {
                LessonWordsState(state = state, onIntent = onIntent)
            }
            LessonWordsWayOn(
                state = state,
                visit = visit,
                onIntent = onIntent,
                onReviewsOpen = onReviewsOpen,
                onHomeOpen = onHomeOpen,
                onClose = onClose,
            )
        }
    }
}

private fun filledOf(state: LessonWordsUiState): Float = when (state) {
    LessonWordsUiState.Loading,
    LessonWordsUiState.Failed,
    LessonWordsUiState.NothingToRead,
    is LessonWordsUiState.EveryWordKept,
    is LessonWordsUiState.NothingToPractice,
    -> 0f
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
        LessonWordsUiState.NothingToRead -> NoWordShown(line = chromeResource(R.string.lessons_lesson_nothing_to_read))
        is LessonWordsUiState.EveryWordKept -> {
            LessonHeader(number = state.number, theme = state.theme)
            NoWordShown(line = chromeResource(R.string.lessons_kept_every_word))
        }
        is LessonWordsUiState.NothingToPractice -> NothingToPractice(keptCount = state.keptCount)
        is LessonWordsUiState.Reading -> {
            if (state.keptCount > 0) KeptCountLine(keptCount = state.keptCount)
            ReadingWordBlock(reading = state, onIntent = onIntent)
        }
        is LessonWordsUiState.OutLoud -> OutLoudPart(outLoud = state, onIntent = onIntent)
    }
}

private val wordBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.placeCard, MyGameSizes.secondary, MyGameSizes.action),
)

private val outLoudBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.action),
)

@Composable
private fun NoWordShown(line: MyGameLabel, modifier: Modifier = Modifier) {
    MyGameCard(modifier = modifier) {
        MyGameText(
            label = line,
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.padding(vertical = MyGameSpacing.step4),
        )
    }
}

@Composable
private fun KeptCountLine(keptCount: Int, modifier: Modifier = Modifier) {
    MyGameText(
        label = rememberPlayerCopy().keptCountLineOf(keptCount),
        style = MyGameTypography.caption,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier,
    )
}

@Composable
private fun NothingToPractice(keptCount: Int) {
    ScreenTitle(label = chromeResource(R.string.lessons_practice_none))
    if (keptCount > 0) NoWordShown(line = rememberPlayerCopy().keptCountLineOf(keptCount))
}

@Composable
private fun ScreenTitle(label: MyGameLabel, modifier: Modifier = Modifier) {
    MyGameText(
        label = label,
        style = MyGameTypography.title,
        color = MyGameTheme.colors.ink,
        modifier = modifier.semantics(mergeDescendants = label.translation != null) { heading() },
    )
}

@Composable
private fun LessonHeader(number: Int, theme: String, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        ScreenTitle(label = rememberPlayerCopy().lessonTitleOf(number))
        MyGameText(
            text = englishTextOf(theme),
            style = MyGameTypography.reading,
            color = MyGameTheme.colors.ink,
        )
    }
}
