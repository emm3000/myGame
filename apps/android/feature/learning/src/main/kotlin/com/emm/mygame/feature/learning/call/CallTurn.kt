package com.emm.mygame.feature.learning.call

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.core.ui.voice.ListenButton
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlin.time.Instant

@Composable
internal fun CallTurn(
    ongoing: CallUiState.Ongoing,
    serverNow: () -> Instant?,
    onIntent: (CallIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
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
        if (ongoing.isLineUnheard) WaitingLine(onListen = { onIntent(CallIntent.ListenTapped) })
        when (val step: Step = ongoing.step) {
            Step.Speaking -> StopButton(onStop = { onIntent(CallIntent.StopTapped) })
            Step.Replying, Step.Unreadable, Step.Waiting -> ReplyControls(ongoing = ongoing, onIntent = onIntent)
            is Step.Broken -> BrokenLine(
                reply = ongoing.reply,
                canResend = step.canResend,
                onSendAgain = { onIntent(CallIntent.SendAgainTapped) },
            )
            is Step.BudgetSpent -> {
                SentReply(reply = ongoing.reply)
                CallRefusalLine(
                    refusal = CallRefusal.BudgetSpent(step.nextAt),
                    serverNow = serverNow,
                    modifier = Modifier.bringIntoViewRequester(rememberRevealOnce(step)),
                )
            }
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
private fun WaitingLine(onListen: () -> Unit) {
    ListenButton(
        canListen = true,
        isSounding = false,
        busyDescription = chromeResource(R.string.review_waiting),
        onListen = onListen,
    )
}
