package com.emm.mygame.feature.school.words

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.school.R

@Composable
internal fun WordTakeControls(
    recorder: LessonWordsUiState.Recorder,
    hasTake: Boolean,
    isTakeSounding: Boolean,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        RecordButton(recorder = recorder, onIntent = onIntent)
        if (hasTake && recorder !is LessonWordsUiState.Recorder.Recording) {
            PlayTakeButton(isSounding = isTakeSounding, onIntent = onIntent)
        }
        if (recorder == LessonWordsUiState.Recorder.Denied) {
            MyGameTextLink(
                label = fixedLabel(R.string.school_lesson_word_record_settings),
                onClick = { onIntent(LessonWordsIntent.RecordSettingsTapped) },
            )
        }
    }
}

@Composable
private fun RecordButton(
    recorder: LessonWordsUiState.Recorder,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val recording: LessonWordsUiState.Recorder.Recording? = recorder as? LessonWordsUiState.Recorder.Recording
    val tapped: LessonWordsIntent =
        if (recording == null) LessonWordsIntent.RecordTapped else LessonWordsIntent.StopTapped
    MyGameOutlinedButton(
        label = fixedLabel(R.string.school_lesson_word_record),
        isBusy = recorder == LessonWordsUiState.Recorder.Asking,
        busyDescription = chromeResource(R.string.school_waiting),
        onClick = { onIntent(tapped) },
        modifier = modifier,
        blockedReason = if (recorder == LessonWordsUiState.Recorder.Denied) {
            fixedLabel(R.string.school_lesson_word_record_denied)
        } else {
            null
        },
        sound = recordingSound(recording?.left),
    )
}

@Composable
private fun PlayTakeButton(
    isSounding: Boolean,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    MyGameOutlinedButton(
        label = fixedLabel(R.string.school_lesson_word_take_play),
        isBusy = false,
        busyDescription = chromeResource(R.string.school_waiting),
        onClick = { onIntent(LessonWordsIntent.PlayTakeTapped) },
        modifier = modifier,
        sound = stoppableSound(isSounding),
    )
}
