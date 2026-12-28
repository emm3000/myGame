package com.emm.mygame.feature.learning.call

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.ReplyFault
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class CallEndTest : OngoingCallFixture() {

    private val endWithOneSaid: CallUiState = CallUiState.Ended(asked, saidWords = setOf(asked.first().word))

    private val endWithNoneSaid: CallUiState = CallUiState.Ended(asked, saidWords = emptySet())

    @Test
    fun `the end opens once the goodbye was said`() = runTest {
        val viewModel: CallViewModel = goodbye()

        finishLine()

        assertEquals(endWithOneSaid, viewModel.state.value)
    }

    @Test
    fun `a goodbye whose voice starts and then fails stays to be read or heard again`() = runTest {
        val viewModel: CallViewModel = goodbye()
        voice.startSounding()
        runCurrent()

        voice.stop()
        runCurrent()

        assertEquals(
            secondTurn.copy(line = GOODBYE, step = Step.Over, isLineUnheard = true),
            viewModel.state.value,
        )
    }

    @Test
    fun `Hang up after a reply opens the end with what was said so far`() = runTest {
        val viewModel: CallViewModel = openReply()
        lineArrives()
        sendReply(viewModel)

        tap(viewModel, CallIntent.HangUpTapped)

        assertEquals(endWithOneSaid to false, viewModel.state.value to voice.isSpeaking)
    }

    @Test
    fun `Hang up after a first line that failed opens the end with the phrases its reply said`() = runTest {
        val viewModel: CallViewModel = openReply()
        calls.answerReply(CallReplyResult.LineFailed(resendsLeft = 0, saidWords = listOf(asked.first().word)))
        sendReply(viewModel)

        tap(viewModel, CallIntent.HangUpTapped)

        assertEquals(endWithOneSaid, viewModel.state.value)
    }

    @Test
    fun `hanging up with no reply sent opens no end`() = runTest {
        val viewModel: CallViewModel = openReply()
        tap(viewModel, CallIntent.ReplyChanged(REPLY))

        viewModel.effects.test {
            tap(viewModel, CallIntent.HangUpTapped)

            assertEquals(CallEffect.Left, awaitItem())
        }
    }

    @Test
    fun `a first reply that was refused opens no end`() = runTest {
        val refusals: List<CallReplyResult> = listOf(
            CallReplyResult.Refused(ReplyFault.NoLetter),
            CallReplyResult.BudgetSpent(nextAt = Instant.parse("2026-12-29T09:00:00Z")),
        )

        refusals.forEach { refusal: CallReplyResult ->
            val viewModel: CallViewModel = openReply()
            calls.answerReply(refusal)
            sendReply(viewModel)
            viewModel.effects.test {
                tap(viewModel, CallIntent.HangUpTapped)

                assertEquals(CallEffect.Left, awaitItem())
            }
        }
    }

    @Test
    fun `a line that arrives after Hang up changes no end and is not said`() = runTest {
        val viewModel: CallViewModel = openReply()
        sendReply(viewModel)
        tap(viewModel, CallIntent.HangUpTapped)

        lineArrives(line = GOODBYE, isLast = true)
        runCurrent()

        assertEquals(endWithNoneSaid to listOf(listOf(FIRST_LINE)), viewModel.state.value to voice.said)
        assertEquals(emptyList<Instant>(), finishedCalls.finished)
    }

    @Test
    fun `a call that reached the goodbye counts once, at its instant`() = runTest {
        val viewModel: CallViewModel = goodbye()

        tap(viewModel, CallIntent.StopTapped)

        assertEquals(listOf(callAt), finishedCalls.finished)
    }

    @Test
    fun `a call hung up before the goodbye does not count`() = runTest {
        val viewModel: CallViewModel = openReply()
        lineArrives()
        sendReply(viewModel)

        tap(viewModel, CallIntent.HangUpTapped)

        assertEquals(emptyList<Instant>(), finishedCalls.finished)
    }
}
