package com.emm.mygame.feature.account.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.account.VerificationResendResult
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.readUntilReached
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EmailNoticeViewModel(
    private val sessions: SessionRepository,
    private val learner: LearnerRepository,
) : ViewModel() {

    private val _state: MutableStateFlow<EmailNoticeUiState> = MutableStateFlow(EmailNoticeUiState.Loading)

    val state: StateFlow<EmailNoticeUiState> = _state.asStateFlow()

    private var reading: Job? = null

    private var resending: Job? = null

    fun onIntent(intent: EmailNoticeIntent) {
        when (intent) {
            EmailNoticeIntent.ScreenShown -> read()
            EmailNoticeIntent.ScreenHidden -> reading?.cancel()
            EmailNoticeIntent.RetryTapped -> retry()
            EmailNoticeIntent.ResendTapped -> resend()
        }
    }

    private fun retry() {
        if (_state.value != EmailNoticeUiState.Failed) return
        read()
        viewModelScope.launch { learner.read() }
    }

    private fun read() {
        reading?.cancel()
        _state.update { current: EmailNoticeUiState ->
            if (current == EmailNoticeUiState.Failed) EmailNoticeUiState.Loading else current
        }
        reading = viewModelScope.launch {
            readUntilReached(::readPlayer, onUnreachable = ::fail)?.let(::drawPlayer)
        }
    }

    private suspend fun readPlayer(): ReadAnswer<SignedInPlayer> =
        when (val answer: RestoreResult = sessions.restore()) {
            is RestoreResult.SignedIn -> ReadAnswer.Read(answer.player)
            RestoreResult.SignedOut, RestoreResult.Unreadable -> ReadAnswer.Ended
            RestoreResult.Unreachable -> ReadAnswer.Unreachable
        }

    private fun fail() {
        _state.update { current: EmailNoticeUiState ->
            if (current == EmailNoticeUiState.Loading) EmailNoticeUiState.Failed else current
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
