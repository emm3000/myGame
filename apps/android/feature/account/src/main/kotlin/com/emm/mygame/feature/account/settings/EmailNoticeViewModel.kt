package com.emm.mygame.feature.account.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.account.VerificationResendResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EmailNoticeViewModel(private val sessions: SessionRepository) : ViewModel() {

    private val _state: MutableStateFlow<EmailNoticeUiState> = MutableStateFlow(EmailNoticeUiState.Hidden)

    val state: StateFlow<EmailNoticeUiState> = _state.asStateFlow()

    private var reading: Job? = null

    private var resending: Job? = null

    fun onIntent(intent: EmailNoticeIntent) {
        when (intent) {
            EmailNoticeIntent.ScreenShown -> read()
            EmailNoticeIntent.ScreenHidden -> reading?.cancel()
            EmailNoticeIntent.ResendTapped -> resend()
        }
    }

    private fun read() {
        reading?.cancel()
        reading = viewModelScope.launch {
            when (val answer: RestoreResult = sessions.restore()) {
                is RestoreResult.SignedIn -> drawPlayer(answer.player)
                RestoreResult.SignedOut, RestoreResult.Unreachable -> Unit
            }
        }
    }

    private fun resend() {
        if (resending?.isActive == true) return
        resending = viewModelScope.launch {
            showResend(EmailNoticeUiState.Resend.Sending)
            showResend(outcomeOf(sessions.resendVerification()))
        }
    }

    private fun showResend(resend: EmailNoticeUiState.Resend) {
        _state.update { current: EmailNoticeUiState ->
            if (current is EmailNoticeUiState.Unverified) current.copy(resend = resend) else current
        }
    }

    private fun drawPlayer(player: SignedInPlayer) {
        _state.update { current: EmailNoticeUiState ->
            when {
                player.isEmailVerified -> EmailNoticeUiState.Hidden
                current is EmailNoticeUiState.Unverified -> current
                else -> EmailNoticeUiState.Unverified(resend = EmailNoticeUiState.Resend.Idle)
            }
        }
    }
}

private fun outcomeOf(answer: VerificationResendResult): EmailNoticeUiState.Resend = when (answer) {
    VerificationResendResult.Sent -> EmailNoticeUiState.Resend.Sent
    VerificationResendResult.MailNotSent -> EmailNoticeUiState.Resend.MailNotSent
    VerificationResendResult.Unreachable -> EmailNoticeUiState.Resend.Unreachable
}
