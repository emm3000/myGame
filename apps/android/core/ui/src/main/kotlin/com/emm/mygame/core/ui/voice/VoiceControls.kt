package com.emm.mygame.core.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.R
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.core.ui.voice.VoiceControlsState.Sounding

@Composable
fun VoiceControls(
    state: VoiceControlsState,
    taps: VoiceControlsTaps,
    busyDescription: MyGameLabel,
    durationCopy: DurationCopy,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        ListenButton(
            canListen = state.canListen,
            isSounding = state.sounding == Sounding.Voice,
            busyDescription = busyDescription,
            onListen = taps.onListen,
        )
        RecordButton(
            recorder = state.recorder,
            longest = longestFrameTake,
            onRecord = taps.onRecord,
            onStop = taps.onStop,
            busyDescription = busyDescription,
            durationCopy = durationCopy,
        )
        if (state.hasTake) {
            MyGameOutlinedButton(
                label = fixedLabel(R.string.ui_voice_take_play),
                isBusy = false,
                busyDescription = busyDescription,
                onClick = taps.onTakePlay,
                sound = stoppableSound(isSounding = state.sounding == Sounding.Take),
            )
        }
        if (state.recorder == Recorder.Denied) RecordSettingsLink(onOpen = taps.onRecordSettingsOpen)
    }
}
