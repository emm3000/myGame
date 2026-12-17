package com.emm.mygame.feature.lessons.text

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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.ReadingBlock
import com.emm.mygame.core.ui.ReadingSentences
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.core.ui.voice.SayIt
import com.emm.mygame.core.ui.voice.VoiceControlsTaps
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.lessonsDurationCopy

@Composable
internal fun LessonsTextScreen(
    state: LessonsTextUiState,
    onIntent: (LessonsTextIntent) -> Unit,
    onLessonsOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MyGameSpacing.step4, vertical = MyGameSpacing.step8),
    ) {
        MyGameSkeleton(
            isLoading = state == LessonsTextUiState.Loading,
            loadingLabel = chromeResource(R.string.lessons_loading).spoken,
            blocks = lessonsTextBlocks,
        ) {
            LessonsTextState(state = state, onIntent = onIntent, onLessonsOpen = onLessonsOpen)
        }
    }
}

@Composable
private fun LessonsTextState(
    state: LessonsTextUiState,
    onIntent: (LessonsTextIntent) -> Unit,
    onLessonsOpen: () -> Unit,
) {
    when (state) {
        LessonsTextUiState.Loading -> Unit
        LessonsTextUiState.Failed -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.lessons_refusal_unexpected),
            actionLabel = chromeResource(R.string.lessons_try_again),
            onAction = { onIntent(LessonsTextIntent.RetryTapped) },
        )
        LessonsTextUiState.NotOpen -> {
            MyGameText(
                label = chromeResource(R.string.lessons_lesson_nothing_to_read),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
            LessonsLink(onLessonsOpen = onLessonsOpen)
        }
        is LessonsTextUiState.Reading -> {
            TextReading(reading = state, onIntent = onIntent)
            LessonsLink(onLessonsOpen = onLessonsOpen)
        }
    }
}

private val lessonsTextBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.placeCard),
)

@Composable
private fun TextReading(
    reading: LessonsTextUiState.Reading,
    onIntent: (LessonsTextIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = englishTextOf(reading.text.title),
            style = MyGameTypography.title,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        ReadingBlock(
            sentences = ReadingSentences(reading.text.sentences),
            tapped = reading.tapped,
            openSentence = reading.openIndex,
            onSpanTap = { at: ReadingSpan -> onIntent(LessonsTextIntent.WordTapped(at)) },
            underSentence = { sentence: Int ->
                SayIt(
                    open = reading.open.takeIf { sentence == reading.openIndex },
                    onSay = { onIntent(LessonsTextIntent.SayTapped(reading.text.sentences[sentence].frameText())) },
                    taps = voiceTapsOf(onIntent),
                    busyDescription = chromeResource(R.string.lessons_waiting),
                    durationCopy = lessonsDurationCopy,
                )
            },
        )
    }
}

private fun voiceTapsOf(onIntent: (LessonsTextIntent) -> Unit): VoiceControlsTaps = VoiceControlsTaps(
    onListen = { onIntent(LessonsTextIntent.ListenTapped) },
    onRecord = { onIntent(LessonsTextIntent.RecordTapped) },
    onStop = { onIntent(LessonsTextIntent.StopTapped) },
    onTakePlay = { onIntent(LessonsTextIntent.PlayTakeTapped) },
    onRecordSettingsOpen = { onIntent(LessonsTextIntent.RecordSettingsTapped) },
)

@Composable
private fun LessonsLink(onLessonsOpen: () -> Unit, modifier: Modifier = Modifier) {
    MyGameOutlinedDoor(
        label = chromeResource(R.string.lessons_go_to_lessons),
        onClick = onLessonsOpen,
        modifier = modifier,
    )
}
