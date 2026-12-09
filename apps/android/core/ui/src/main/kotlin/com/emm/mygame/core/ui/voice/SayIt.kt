package com.emm.mygame.core.ui.voice

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.DurationCopy
import com.emm.mygame.core.ui.R
import com.emm.mygame.core.ui.fixedLabel

@Composable
fun SayIt(
    open: OpenSentence?,
    onSay: () -> Unit,
    taps: VoiceControlsTaps,
    busyDescription: MyGameLabel,
    durationCopy: DurationCopy,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        MyGameTextLink(
            label = fixedLabel(R.string.ui_voice_sentence_say),
            onClick = onSay,
            modifier = Modifier.semantics { selected = open != null },
        )
        open?.let { held: OpenSentence ->
            VoiceControls(
                state = held.voice,
                taps = taps,
                busyDescription = busyDescription,
                durationCopy = durationCopy,
            )
        }
    }
}
