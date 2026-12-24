package com.emm.mygame.core.ui.voice

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameButtonSound
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.R
import com.emm.mygame.core.ui.durationLabelOf
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import kotlin.time.Duration

@Composable
fun RecordButton(
    recorder: Recorder,
    longest: Duration,
    onRecord: () -> Unit,
    onStop: () -> Unit,
    busyDescription: MyGameLabel,
    durationCopy: DurationCopy,
    modifier: Modifier = Modifier,
) {
    val recording: Recorder.Recording? = recorder as? Recorder.Recording
    MyGameOutlinedButton(
        label = fixedLabel(R.string.ui_voice_record),
        isBusy = recorder == Recorder.Asking,
        busyDescription = busyDescription,
        onClick = if (recording == null) onRecord else onStop,
        modifier = modifier,
        blockedReason = if (recorder == Recorder.Denied) fixedLabel(R.string.ui_voice_record_denied) else null,
        sound = MyGameButtonSound(
            label = fixedLabel(R.string.ui_voice_record_stop),
            isRunning = recording != null,
            mark = MyGameButtonSound.Mark.Recording(
                timeLeft = rememberPlayerCopy().fixedCopy {
                    durationLabelOf(recording?.left ?: longest, durationCopy)
                },
            ),
        ),
    )
}

@Composable
fun RecordSettingsLink(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    MyGameTextLink(
        label = fixedLabel(R.string.ui_voice_record_settings),
        onClick = onOpen,
        modifier = modifier,
    )
}
