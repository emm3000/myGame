package com.emm.mygame.feature.account.password

import app.cash.turbine.test
import com.emm.mygame.core.model.account.PasswordResetResult
import com.emm.mygame.core.model.account.PasswordResetToken
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class ResetPasswordViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val mailedToken: PasswordResetToken = PasswordResetToken("rbi-I29wMEaqgA12gHRHjVk7zceeOXQn")

    private val recordedFrame: String = "This is my home."

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    @Test
    fun `opens a mailed link on a blank form`() = runTest {
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(FakeSessionRepository(), recorder, mailedToken)

        assertEquals(form(password = "", status = ResetPasswordUiState.FormStatus.Idle), viewModel.state.value)
    }

    @Test
    fun `opens a link without a token on the refused link`() = runTest {
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(FakeSessionRepository(), recorder, token = null)

        assertEquals(ResetPasswordUiState.LinkRefused, viewModel.state.value)
    }

    @Test
    fun `sends nothing for a link without a token`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, token = null)

        typeAndSubmit(viewModel, password = "hierro-y-lana")

        assertEquals(emptyList<FakeSessionRepository.PasswordReset>(), sessions.passwordResets)
    }

    @Test
    fun `sends the mailed token with the password the player typed`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)

        typeAndSubmit(viewModel, password = "hierro-y-lana")

        assertEquals(
            listOf(FakeSessionRepository.PasswordReset(token = mailedToken, password = "hierro-y-lana")),
            sessions.passwordResets,
        )
    }

    @Test
    fun `sends a short password without checking its length`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)

        typeAndSubmit(viewModel, password = "corta")

        assertEquals(
            listOf(FakeSessionRepository.PasswordReset(token = mailedToken, password = "corta")),
            sessions.passwordResets,
        )
    }

    @Test
    fun `drops a second tap while the change waits`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        typeAndSubmit(viewModel, password = "hierro-y-lana")

        viewModel.onIntent(ResetPasswordIntent.SubmitTapped)

        assertEquals(1, sessions.passwordResets.size)
    }

    @Test
    fun `marks the form sending while the api answers`() = runTest {
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(FakeSessionRepository(), recorder, mailedToken)

        typeAndSubmit(viewModel, password = "hierro-y-lana")

        assertEquals(
            form(password = "hierro-y-lana", status = ResetPasswordUiState.FormStatus.Sending),
            viewModel.state.value,
        )
    }

    @Test
    fun `shows the changed password once the api replaces it`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        typeAndSubmit(viewModel, password = "hierro-y-lana")

        viewModel.state.test {
            skipItems(1)
            sessions.answerPasswordChange(PasswordResetResult.Changed)
            assertEquals(ResetPasswordUiState.Changed, awaitItem())
        }
    }

    @Test
    fun `shows the refused link when the api refuses the token`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        typeAndSubmit(viewModel, password = "hierro-y-lana")

        viewModel.state.test {
            skipItems(1)
            sessions.answerPasswordChange(PasswordResetResult.LinkRefused)
            assertEquals(ResetPasswordUiState.LinkRefused, awaitItem())
        }
    }

    @Test
    fun `keeps the form with the weak password line when the api refuses the password`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        typeAndSubmit(viewModel, password = "corta")

        viewModel.state.test {
            skipItems(1)
            sessions.answerPasswordChange(PasswordResetResult.WeakPassword)
            assertEquals(form(password = "corta", status = ResetPasswordUiState.FormStatus.WeakPassword), awaitItem())
        }
    }

    @Test
    fun `keeps the form with the unexpected line when the api cannot be reached`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        typeAndSubmit(viewModel, password = "hierro-y-lana")

        viewModel.state.test {
            skipItems(1)
            sessions.answerPasswordChange(PasswordResetResult.Unreachable)
            assertEquals(
                form(password = "hierro-y-lana", status = ResetPasswordUiState.FormStatus.Unexpected),
                awaitItem(),
            )
        }
    }

    @Test
    fun `deletes every take once the password is changed`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        recorder.holdTake(recordedFrame)
        FakeTalkTakes(recorder).holdKept(TalkTask.Bug, Instant.parse("2026-12-24T09:00:00Z"))
        typeAndSubmit(viewModel, password = "hierro-y-lana")

        sessions.answerPasswordChange(PasswordResetResult.Changed)
        runCurrent()

        assertFalse(recordedFrame in recorder.heldFrames)
        assertEquals(emptySet<TakeName>(), recorder.heldKeptTakes)
    }

    @Test
    fun `keeps the takes when the link is refused`() = runTest {
        val sessions: FakeSessionRepository = FakeSessionRepository()
        val viewModel: ResetPasswordViewModel = ResetPasswordViewModel(sessions, recorder, mailedToken)
        recorder.holdTake(recordedFrame)
        typeAndSubmit(viewModel, password = "hierro-y-lana")

        sessions.answerPasswordChange(PasswordResetResult.LinkRefused)
        runCurrent()

        assertTrue(recordedFrame in recorder.heldFrames)
    }

    private fun typeAndSubmit(viewModel: ResetPasswordViewModel, password: String) {
        viewModel.onIntent(ResetPasswordIntent.PasswordChanged(password))
        viewModel.onIntent(ResetPasswordIntent.SubmitTapped)
    }

    private fun form(password: String, status: ResetPasswordUiState.FormStatus): ResetPasswordUiState.Form =
        ResetPasswordUiState.Form(password = password, status = status)
}
