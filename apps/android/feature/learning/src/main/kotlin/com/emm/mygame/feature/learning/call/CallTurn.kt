package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.field.MyGameTextArea
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.call.CallUiState.Step

@Composable
internal fun CallTurn(ongoing: CallUiState.Ongoing, onIntent: (CallIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = englishTextOf(ongoing.line),
            style = MyGameTypography.reading,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics {
                if (ongoing.step != Step.Speaking) liveRegion = LiveRegionMode.Polite
            },
        )
        AskedPhrases(ongoing = ongoing)
        when (ongoing.step) {
            Step.Speaking -> StopButton(onStop = { onIntent(CallIntent.StopTapped) })
            Step.Replying, Step.Waiting -> ReplyControls(ongoing = ongoing, onIntent = onIntent)
            Step.Over -> Unit
        }
        MyGameTextLink(
            label = fixedLabel(R.string.call_hang_up),
            onClick = { onIntent(CallIntent.HangUpTapped) },
        )
    }
}

@Composable
private fun StopButton(onStop: () -> Unit) {
    MyGameOutlinedButton(
        label = fixedLabel(R.string.call_stop),
        isBusy = false,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onStop,
    )
}

@Composable
private fun ReplyControls(ongoing: CallUiState.Ongoing, onIntent: (CallIntent) -> Unit) {
    val focus: FocusManager = LocalFocusManager.current
    val isWaiting: Boolean = ongoing.step == Step.Waiting
    UnlearnedInput {
        MyGameTextArea(
            value = ongoing.reply,
            label = fixedLabel(R.string.call_reply_field),
            isReadOnly = isWaiting,
            onValueChange = { text: String -> onIntent(CallIntent.ReplyChanged(text)) },
        )
    }
    MyGameButton(
        label = fixedLabel(R.string.call_send),
        isBusy = isWaiting,
        busyDescription = fixedLabel(R.string.call_thinking),
        onClick = {
            focus.clearFocus()
            onIntent(CallIntent.SendTapped)
        },
    )
    MyGameTextLink(
        label = fixedLabel(R.string.call_start_over),
        onClick = { onIntent(CallIntent.StartOverTapped) },
        isEnabled = !isWaiting,
    )
}
