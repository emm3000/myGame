package com.emm.mygame.feature.lessons.words

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.voice.ListenButton
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.lessons.R

@Composable
internal fun LessonListenButton(
    voice: VoiceControlsState,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    ListenButton(
        canListen = voice.canListen,
        isSounding = voice.sounding == VoiceControlsState.Sounding.Voice,
        busyDescription = chromeResource(R.string.lessons_waiting),
        onListen = { onIntent(LessonWordsIntent.ListenTapped) },
        modifier = modifier,
    )
}
