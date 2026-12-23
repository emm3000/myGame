package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.emm.mygame.core.designsystem.theme.MyGamePreviewSurface
import com.emm.mygame.core.designsystem.theme.PreviewMyGame

private class EmailNoticeUiStates : PreviewParameterProvider<EmailNoticeUiState> {

    override val values: Sequence<EmailNoticeUiState> = sequenceOf(
        EmailNoticeUiState.Loading,
        EmailNoticeUiState.Failed,
        EmailNoticeUiState.Unverified(EmailNoticeUiState.Resend.Idle),
        EmailNoticeUiState.Unverified(EmailNoticeUiState.Resend.Sending),
        EmailNoticeUiState.Unverified(EmailNoticeUiState.Resend.Sent),
        EmailNoticeUiState.Unverified(EmailNoticeUiState.Resend.MailNotSent),
        EmailNoticeUiState.Unverified(EmailNoticeUiState.Resend.Unreachable),
    )
}

@PreviewMyGame
@Composable
private fun EmailNoticeScreenPreview(@PreviewParameter(EmailNoticeUiStates::class) state: EmailNoticeUiState) {
    MyGamePreviewSurface {
        EmailNoticeScreen(state = state, onIntent = {})
    }
}
