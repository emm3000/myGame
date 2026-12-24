package com.emm.mygame.feature.learning.talk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.voice.RecordButton
import com.emm.mygame.core.ui.voice.RecordSettingsLink
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.learningDurationCopy

@Composable
internal fun TakeControls(
    taking: TalkUiState.Taking,
    hasTakeLine: Boolean,
    onIntent: (TalkIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        taking.lost?.let { lost: TalkUiState.LostTake -> MyGameInlineAlert(message = fixedCopyResource(lost.line)) }
        if (hasTakeLine) TakeLine(place = taking.place)
        RecordButton(
            recorder = taking.recorder,
            longest = taking.place.longest,
            onRecord = { onIntent(TalkIntent.RecordTapped) },
            onStop = { onIntent(TalkIntent.StopTapped) },
            busyDescription = chromeResource(R.string.review_waiting),
            durationCopy = learningDurationCopy,
        )
        if (taking.recorder == Recorder.Denied) {
            RecordSettingsLink(onOpen = { onIntent(TalkIntent.RecordSettingsTapped) })
        }
    }
}

@Composable
internal fun TakeLine(place: TalkPlace, modifier: Modifier = Modifier) {
    MyGameText(
        text = fixedCopyResource(
            R.string.talk_take,
            "number" to (place.ordinal + 1).toString(),
            "seconds" to place.longest.inWholeSeconds.toString(),
        ),
        style = MyGameTypography.body,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
