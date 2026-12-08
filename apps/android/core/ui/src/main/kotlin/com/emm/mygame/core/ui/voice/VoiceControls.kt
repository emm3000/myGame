package com.emm.mygame.core.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameButtonSound
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.R
import com.emm.mygame.core.ui.durationLabelOf
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.core.ui.voice.VoiceControlsState.Sounding
import kotlin.time.Duration

@Composable
fun VoiceControls(
    state: VoiceControlsState,
    taps: VoiceControlsTaps,
    busyDescription: MyGameLabel,
    durationCopy: DurationCopy,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameOutlinedButton(
            label = fixedLabel(R.string.ui_voice_listen),
            isBusy = false,
            busyDescription = busyDescription,
            onClick = taps.onListen,
            blockedReason = if (state.canListen) null else fixedLabel(R.string.ui_voice_listen_blocked),
            sound = stoppableSound(isSounding = state.sounding == Sounding.Voice),
        )
        RecordButton(
            recorder = state.recorder,
            taps = taps,
            busyDescription = busyDescription,
            durationCopy = durationCopy,
        )
        if (state.hasTake && state.recorder !is Recorder.Recording) {
            MyGameOutlinedButton(
                label = fixedLabel(R.string.ui_voice_take_play),
                isBusy = false,
                busyDescription = busyDescription,
                onClick = taps.onTakePlay,
                sound = stoppableSound(isSounding = state.sounding == Sounding.Take),
            )
        }
        if (state.recorder == Recorder.Denied) {
            MyGameTextLink(
                label = fixedLabel(R.string.ui_voice_record_settings),
                onClick = taps.onRecordSettingsOpen,
            )
        }
    }
}

@Composable
private fun RecordButton(
    recorder: Recorder,
    taps: VoiceControlsTaps,
    busyDescription: MyGameLabel,
    durationCopy: DurationCopy,
    modifier: Modifier = Modifier,
) {
    val recording: Recorder.Recording? = recorder as? Recorder.Recording
    MyGameOutlinedButton(
        label = fixedLabel(R.string.ui_voice_record),
        isBusy = recorder == Recorder.Asking,
        busyDescription = busyDescription,
        onClick = if (recording == null) taps.onRecord else taps.onStop,
        modifier = modifier,
        blockedReason = if (recorder == Recorder.Denied) fixedLabel(R.string.ui_voice_record_denied) else null,
        sound = recordingSound(left = recording?.left, durationCopy = durationCopy),
    )
}

@Composable
private fun stoppableSound(isSounding: Boolean): MyGameButtonSound = MyGameButtonSound(
    label = fixedLabel(R.string.ui_voice_record_stop),
    isRunning = isSounding,
    mark = MyGameButtonSound.Mark.Sounding,
)

@Composable
private fun recordingSound(left: Duration?, durationCopy: DurationCopy): MyGameButtonSound = MyGameButtonSound(
    label = fixedLabel(R.string.ui_voice_record_stop),
    isRunning = left != null,
    mark = MyGameButtonSound.Mark.Recording(
        timeLeft = rememberPlayerCopy().fixedCopy {
            durationLabelOf(left ?: PhoneRecorder.longestTake, durationCopy)
        },
    ),
)
