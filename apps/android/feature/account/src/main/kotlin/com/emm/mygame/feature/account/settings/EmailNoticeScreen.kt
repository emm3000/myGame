package com.emm.mygame.feature.account.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.feature.account.R

@Composable
internal fun EmailNoticeScreen(
    state: EmailNoticeUiState,
    onIntent: (EmailNoticeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tallestDrawn: Int by remember { mutableIntStateOf(0) }
    val heldHeight: Dp = with(LocalDensity.current) { tallestDrawn.toDp() }
    Box(
        modifier = modifier
            .heightIn(min = heldHeight)
            .onSizeChanged { drawn: IntSize -> tallestDrawn = maxOf(tallestDrawn, drawn.height) },
    ) {
        MyGameSkeleton(
            isLoading = state == EmailNoticeUiState.Loading,
            loadingLabel = stringResource(R.string.settings_email_reading),
            blocks = noticeBlocks,
        ) {
            ReadNotice(state = state, onIntent = onIntent)
        }
    }
}

@Composable
private fun ReadNotice(state: EmailNoticeUiState, onIntent: (EmailNoticeIntent) -> Unit) {
    when (state) {
        EmailNoticeUiState.Loading, EmailNoticeUiState.Hidden -> Unit
        EmailNoticeUiState.Failed -> MyGameErrorBanner(
            message = stringResource(R.string.settings_email_unreachable),
            actionLabel = stringResource(R.string.settings_retry),
            onAction = { onIntent(EmailNoticeIntent.RetryTapped) },
        )
        is EmailNoticeUiState.Unverified -> Notice(resend = state.resend, onIntent = onIntent)
    }
}

private val noticeBlocks: MyGameSkeletonBlocks =
    MyGameSkeletonBlocks(listOf(MyGameSizes.secondary, MyGameSizes.control))

@Composable
private fun Notice(
    resend: EmailNoticeUiState.Resend,
    onIntent: (EmailNoticeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        MyGameText(
            text = stringResource(R.string.settings_email_title),
            style = MyGameTypography.label,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        MyGameTextLink(
            label = stringResource(R.string.settings_email_resend),
            isBusy = resend == EmailNoticeUiState.Resend.Sending,
            busyDescription = stringResource(R.string.settings_email_sending),
            onClick = { onIntent(EmailNoticeIntent.ResendTapped) },
        )
        ResendOutcome(resend = resend)
    }
}

@Composable
private fun ResendOutcome(resend: EmailNoticeUiState.Resend, modifier: Modifier = Modifier) {
    when (resend) {
        EmailNoticeUiState.Resend.Idle, EmailNoticeUiState.Resend.Sending -> Unit
        EmailNoticeUiState.Resend.Sent -> MyGameText(
            text = stringResource(R.string.settings_email_sent),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        EmailNoticeUiState.Resend.MailNotSent -> MyGameInlineAlert(
            message = stringResource(R.string.settings_email_refusal_mail_not_sent),
            modifier = modifier,
        )
        EmailNoticeUiState.Resend.Unreachable -> MyGameInlineAlert(
            message = stringResource(R.string.settings_email_unreachable),
            modifier = modifier,
        )
    }
}
