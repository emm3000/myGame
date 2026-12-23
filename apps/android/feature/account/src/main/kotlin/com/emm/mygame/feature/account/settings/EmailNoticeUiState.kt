package com.emm.mygame.feature.account.settings

sealed interface EmailNoticeUiState {

    data object Loading : EmailNoticeUiState

    data object Failed : EmailNoticeUiState

    data object Hidden : EmailNoticeUiState

    data class Unverified(val resend: Resend) : EmailNoticeUiState

    sealed interface Resend {

        data object Idle : Resend

        data object Sending : Resend

        data object Sent : Resend

        data object MailNotSent : Resend

        data object Unreachable : Resend
    }
}
