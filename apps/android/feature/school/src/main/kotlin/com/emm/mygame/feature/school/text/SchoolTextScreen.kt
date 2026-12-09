package com.emm.mygame.feature.school.text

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
import com.emm.mygame.feature.school.R
import com.emm.mygame.feature.school.schoolDurationCopy

@Composable
internal fun SchoolTextScreen(
    state: SchoolTextUiState,
    onIntent: (SchoolTextIntent) -> Unit,
    onSchoolOpen: () -> Unit,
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
            isLoading = state == SchoolTextUiState.Loading,
            loadingLabel = chromeResource(R.string.school_loading).spoken,
            blocks = schoolTextBlocks,
        ) {
            SchoolTextState(state = state, onIntent = onIntent, onSchoolOpen = onSchoolOpen)
        }
    }
}

@Composable
private fun SchoolTextState(
    state: SchoolTextUiState,
    onIntent: (SchoolTextIntent) -> Unit,
    onSchoolOpen: () -> Unit,
) {
    when (state) {
        SchoolTextUiState.Loading -> Unit
        SchoolTextUiState.Failed -> MyGameErrorBanner(
            message = fixedCopyResource(R.string.school_refusal_unexpected),
            actionLabel = chromeResource(R.string.school_try_again),
            onAction = { onIntent(SchoolTextIntent.RetryTapped) },
        )
        SchoolTextUiState.NotOpen -> {
            MyGameText(
                label = chromeResource(R.string.school_lesson_nothing_to_read),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
            LessonsLink(onSchoolOpen = onSchoolOpen)
        }
        is SchoolTextUiState.Reading -> {
            TextReading(reading = state, onIntent = onIntent)
            LessonsLink(onSchoolOpen = onSchoolOpen)
        }
    }
}

private val schoolTextBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.placeCard),
)

@Composable
private fun TextReading(
    reading: SchoolTextUiState.Reading,
    onIntent: (SchoolTextIntent) -> Unit,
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
            onSpanTap = { at: ReadingSpan -> onIntent(SchoolTextIntent.WordTapped(at)) },
            underSentence = { sentence: Int ->
                SayIt(
                    open = reading.open.takeIf { sentence == reading.openIndex },
                    onSay = { onIntent(SchoolTextIntent.SayTapped(reading.text.sentences[sentence].frameText())) },
                    taps = voiceTapsOf(onIntent),
                    busyDescription = chromeResource(R.string.school_waiting),
                    durationCopy = schoolDurationCopy,
                )
            },
        )
    }
}

private fun voiceTapsOf(onIntent: (SchoolTextIntent) -> Unit): VoiceControlsTaps = VoiceControlsTaps(
    onListen = { onIntent(SchoolTextIntent.ListenTapped) },
    onRecord = { onIntent(SchoolTextIntent.RecordTapped) },
    onStop = { onIntent(SchoolTextIntent.StopTapped) },
    onTakePlay = { onIntent(SchoolTextIntent.PlayTakeTapped) },
    onRecordSettingsOpen = { onIntent(SchoolTextIntent.RecordSettingsTapped) },
)

@Composable
private fun LessonsLink(onSchoolOpen: () -> Unit, modifier: Modifier = Modifier) {
    MyGameOutlinedDoor(
        label = chromeResource(R.string.school_go_to_lessons),
        onClick = onSchoolOpen,
        modifier = modifier,
    )
}
