package com.emm.mygame.feature.learning.call

import androidx.annotation.StringRes
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.field.MyGameTextArea
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.call.CallUiState.Step

@Composable
internal fun ReplyControls(ongoing: CallUiState.Ongoing, onIntent: (CallIntent) -> Unit) {
    val focus: FocusManager = LocalFocusManager.current
    val isWaiting: Boolean = ongoing.step == Step.Waiting
    ReplyField(
        reply = ongoing.reply,
        isReadOnly = isWaiting,
        onReplyChange = { text: String -> onIntent(CallIntent.ReplyChanged(text)) },
    )
    if (ongoing.step == Step.Unreadable) FailureLine(line = R.string.call_reply_refused)
    MyGameTextLink(
        label = fixedLabel(R.string.call_start_over),
        onClick = { onIntent(CallIntent.StartOverTapped) },
        isEnabled = !isWaiting,
    )
    MyGameButton(
        label = fixedLabel(R.string.call_send),
        isBusy = isWaiting,
        busyDescription = fixedLabel(R.string.call_thinking),
        onClick = {
            focus.clearFocus()
            onIntent(CallIntent.SendTapped)
        },
    )
}

@Composable
internal fun BrokenLine(reply: String, canResend: Boolean, onSendAgain: () -> Unit) {
    SentReply(reply = reply)
    FailureLine(line = R.string.call_broke_up)
    if (!canResend) return
    MyGameButton(
        label = fixedLabel(R.string.call_send_again),
        isBusy = false,
        busyDescription = chromeResource(R.string.review_waiting),
        onClick = onSendAgain,
    )
}

@Composable
internal fun SentReply(reply: String) {
    ReplyField(reply = reply, isReadOnly = true, onReplyChange = {})
}

@Composable
private fun ReplyField(reply: String, isReadOnly: Boolean, onReplyChange: (String) -> Unit) {
    UnlearnedInput {
        MyGameTextArea(
            value = reply,
            label = fixedLabel(R.string.call_reply_field),
            isReadOnly = isReadOnly,
            onValueChange = onReplyChange,
        )
    }
}

@Composable
private fun FailureLine(@StringRes line: Int) {
    MyGameText(
        text = fixedCopyResource(line),
        style = MyGameTypography.gloss,
        color = MyGameTheme.colors.ink,
        modifier = Modifier
            .bringIntoViewRequester(rememberRevealOnce(line))
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}
