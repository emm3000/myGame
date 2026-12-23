package com.emm.mygame.feature.account.settings

import app.cash.turbine.test
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.account.VerificationResendResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.reads.failedReadRetry
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EmailNoticeViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val learners: FakeLearnerRepository = FakeLearnerRepository()

    private val unverifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer(email = "ines@sotoverde.es", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
        )

    private val verifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer(email = "ines@sotoverde.es", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
        )

    @Test
    fun `draws the notice while the email is unverified`() = runTest {
        val viewModel: EmailNoticeViewModel = EmailNoticeViewModel(sessions, learners)
        sessions.answerRestore(unverifiedSession)

        viewModel.onIntent(EmailNoticeIntent.ScreenShown)

        assertEquals(notice(EmailNoticeUiState.Resend.Idle), viewModel.state.value)
    }

    @Test
    fun `draws no notice once the email is verified`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ScreenHidden)
        sessions.answerRestore(verifiedSession)

        viewModel.onIntent(EmailNoticeIntent.ScreenShown)

        assertEquals(EmailNoticeUiState.Hidden, viewModel.state.value)
    }

    @Test
    fun `keeps the notice when the session cannot be read again`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ScreenHidden)
        sessions.answerRestore(RestoreResult.Unreachable)

        viewModel.onIntent(EmailNoticeIntent.ScreenShown)

        assertEquals(notice(EmailNoticeUiState.Resend.Idle), viewModel.state.value)
    }

    @Test
    fun `draws nothing from a read the screen hid before its answer`() = runTest {
        val viewModel: EmailNoticeViewModel = EmailNoticeViewModel(sessions, learners)
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)

        viewModel.onIntent(EmailNoticeIntent.ScreenHidden)
        sessions.answerRestore(unverifiedSession)

        assertEquals(EmailNoticeUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `draws failed when the session cannot be read`() = runTest {
        val viewModel: EmailNoticeViewModel = shownFailed()

        assertEquals(EmailNoticeUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `draws loading while a retry waits`() = runTest {
        val viewModel: EmailNoticeViewModel = shownFailed()

        viewModel.onIntent(EmailNoticeIntent.RetryTapped)

        assertEquals(EmailNoticeUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `reads again by itself a minute after a failed read`() = runTest {
        val viewModel: EmailNoticeViewModel = shownFailed()
        sessions.answerRestore(unverifiedSession)

        advanceTimeBy(failedReadRetry)
        runCurrent()

        assertEquals(notice(EmailNoticeUiState.Resend.Idle), viewModel.state.value)
    }

    @Test
    fun `a retry replaces the read that waited its minute`() = runTest {
        val viewModel: EmailNoticeViewModel = shownFailed()

        viewModel.onIntent(EmailNoticeIntent.RetryTapped)
        advanceTimeBy(failedReadRetry * 2)
        runCurrent()

        assertEquals(2, sessions.restoreCount)
    }

    @Test
    fun `sends one read for a retry tapped twice`() = runTest {
        val viewModel: EmailNoticeViewModel = shownFailed()

        viewModel.onIntent(EmailNoticeIntent.RetryTapped)
        viewModel.onIntent(EmailNoticeIntent.RetryTapped)

        assertEquals(2, sessions.restoreCount)
    }

    @Test
    fun `reads the learner again on a retry`() = runTest {
        val viewModel: EmailNoticeViewModel = shownFailed()
        learners.answerRead(LearnerReadResult.Read(nothingDue))

        viewModel.onIntent(EmailNoticeIntent.RetryTapped)
        runCurrent()

        assertEquals(nothingDue, learners.learner.value)
    }

    @Test
    fun `marks the resend as waiting while the api answers`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()

        viewModel.onIntent(EmailNoticeIntent.ResendTapped)

        assertEquals(notice(EmailNoticeUiState.Resend.Sending), viewModel.state.value)
    }

    @Test
    fun `drops a second resend while one waits`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ResendTapped)

        viewModel.onIntent(EmailNoticeIntent.ResendTapped)

        assertEquals(1, sessions.resendCount)
    }

    @Test
    fun `draws the sent line after a resend`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()

        viewModel.state.test {
            skipItems(1)
            viewModel.onIntent(EmailNoticeIntent.ResendTapped)
            assertEquals(notice(EmailNoticeUiState.Resend.Sending), awaitItem())
            sessions.answerResend(VerificationResendResult.Sent)
            assertEquals(notice(EmailNoticeUiState.Resend.Sent), awaitItem())
        }
    }

    @Test
    fun `draws the mail-not-sent line on a 503`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ResendTapped)

        sessions.answerResend(VerificationResendResult.MailNotSent)

        assertEquals(notice(EmailNoticeUiState.Resend.MailNotSent), viewModel.state.value)
    }

    @Test
    fun `draws the unreachable line when the resend cannot reach the api`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ResendTapped)

        sessions.answerResend(VerificationResendResult.Unreachable)

        assertEquals(notice(EmailNoticeUiState.Resend.Unreachable), viewModel.state.value)
    }

    @Test
    fun `resends again after a resend the mail server refused`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ResendTapped)
        sessions.answerResend(VerificationResendResult.MailNotSent)

        viewModel.onIntent(EmailNoticeIntent.ResendTapped)

        assertEquals(2, sessions.resendCount)
        assertEquals(notice(EmailNoticeUiState.Resend.Sending), viewModel.state.value)
    }

    @Test
    fun `keeps the sent line when a later read still finds the email unverified`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ResendTapped)
        sessions.answerResend(VerificationResendResult.Sent)
        viewModel.onIntent(EmailNoticeIntent.ScreenHidden)
        sessions.answerRestore(unverifiedSession)

        viewModel.onIntent(EmailNoticeIntent.ScreenShown)

        assertEquals(notice(EmailNoticeUiState.Resend.Sent), viewModel.state.value)
    }

    @Test
    fun `draws no notice from a resend answered after the email is verified`() = runTest {
        val viewModel: EmailNoticeViewModel = shownUnverified()
        viewModel.onIntent(EmailNoticeIntent.ResendTapped)
        viewModel.onIntent(EmailNoticeIntent.ScreenHidden)
        sessions.answerRestore(verifiedSession)
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)

        sessions.answerResend(VerificationResendResult.Sent)

        assertEquals(EmailNoticeUiState.Hidden, viewModel.state.value)
    }

    @Test
    fun `keeps one read in flight when the screen is shown twice`() = runTest {
        val viewModel: EmailNoticeViewModel = EmailNoticeViewModel(sessions, learners)
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)
        sessions.answerRestore(unverifiedSession)

        sessions.answerRestore(verifiedSession)

        assertEquals(notice(EmailNoticeUiState.Resend.Idle), viewModel.state.value)
    }

    private fun shownFailed(): EmailNoticeViewModel {
        val viewModel: EmailNoticeViewModel = EmailNoticeViewModel(sessions, learners)
        sessions.answerRestore(RestoreResult.Unreachable)
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)
        return viewModel
    }

    private fun shownUnverified(): EmailNoticeViewModel {
        val viewModel: EmailNoticeViewModel = EmailNoticeViewModel(sessions, learners)
        sessions.answerRestore(unverifiedSession)
        viewModel.onIntent(EmailNoticeIntent.ScreenShown)
        return viewModel
    }

    private fun notice(resend: EmailNoticeUiState.Resend): EmailNoticeUiState =
        EmailNoticeUiState.Unverified(resend = resend)
}
