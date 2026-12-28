package com.emm.mygame.feature.learning.call

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.ReplyFault
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class CallBrokenLineTest : OngoingCallFixture() {

    private val nextCallAt: Instant = Instant.parse("2026-12-29T09:00:00Z")

    private val sent: CallUiState.Ongoing = opening.copy(reply = REPLY)

    private val failedLine: CallReplyResult = CallReplyResult.LineFailed(resendsLeft = 2, saidWords = emptyList())

    private fun TestScope.replyAnswered(result: CallReplyResult): CallViewModel {
        val viewModel: CallViewModel = openReply()
        calls.answerReply(result)
        sendReply(viewModel)
        return viewModel
    }

    private fun TestScope.stateAfter(result: CallReplyResult): CallUiState = replyAnswered(result).state.value

    @Test
    fun `a failed, slow or unreachable answer keeps the reply to be sent again`() = runTest {
        val broken: CallUiState = sent.copy(step = Step.Broken(canResend = true))

        assertEquals(
            listOf(broken, broken),
            listOf(failedLine, CallReplyResult.Unreachable).map { result -> stateAfter(result) },
        )
    }

    @Test
    fun `a broken line resends nothing by itself`() = runTest {
        val viewModel: CallViewModel = replyAnswered(failedLine)

        viewModel.effects.test {
            advanceUntilIdle()

            expectNoEvents()
            assertEquals(1, calls.replies.size)
        }
    }

    @Test
    fun `after the call's two resends the reply stays and cannot be sent again`() = runTest {
        val spent: CallReplyResult = CallReplyResult.LineFailed(resendsLeft = 0, saidWords = emptyList())
        val viewModel: CallViewModel = replyAnswered(spent)

        tap(viewModel, CallIntent.SendAgainTapped)

        assertEquals(
            sent.copy(step = Step.Broken(canResend = false)) to 1,
            viewModel.state.value to calls.replies.size,
        )
    }

    @Test
    fun `a call that is over, unknown or out of turn keeps the reply and takes no resend`() = runTest {
        val broken: CallUiState = sent.copy(step = Step.Broken(canResend = false))
        val endings: List<CallReplyResult> = listOf(
            CallReplyResult.CallOver,
            CallReplyResult.UnknownCall,
            CallReplyResult.Refused(ReplyFault.OutOfTurn),
        )

        assertEquals(listOf(broken, broken, broken), endings.map { result -> stateAfter(result) })
    }

    @Test
    fun `a reply Dana cannot read stays to be changed and sent`() = runTest {
        val faults: List<ReplyFault> =
            listOf(ReplyFault.Blank, ReplyFault.TooLong, ReplyFault.NoLetter, ReplyFault.NotLatin)

        assertEquals(
            List(faults.size) { sent.copy(step = Step.Unreadable) },
            faults.map { fault -> stateAfter(CallReplyResult.Refused(fault)) },
        )
    }

    @Test
    fun `a changed reply after a refusal is sent as the same turn`() = runTest {
        val viewModel: CallViewModel = replyAnswered(CallReplyResult.Refused(ReplyFault.NotLatin))

        tap(viewModel, CallIntent.ReplyChanged("I missed the bus."))
        val whileWriting: CallUiState = viewModel.state.value
        tap(viewModel, CallIntent.SendTapped)

        assertEquals(
            opening.copy(reply = "I missed the bus.", step = Step.Replying) to
                CallReply(turn = 1, text = "I missed the bus.", exchanges = emptyList()),
            whileWriting to calls.replies.last().second,
        )
    }

    @Test
    fun `a budget spent since Answer keeps the reply and says when the next call opens`() = runTest {
        assertEquals(
            sent.copy(step = Step.BudgetSpent(nextCallAt)),
            stateAfter(CallReplyResult.BudgetSpent(nextCallAt)),
        )
    }

    @Test
    fun `a resend repeats the reply with its turn and its conversation`() = runTest {
        val viewModel: CallViewModel = openReply()
        lineArrives()
        sendReply(viewModel)
        finishLine()
        calls.answerReply(failedLine)
        sendReply(viewModel, "I'll be there soon.")

        tap(viewModel, CallIntent.SendAgainTapped)

        val repeated = answered.id to CallReply(
            turn = 2,
            text = "I'll be there soon.",
            exchanges = listOf(CallExchange(reply = REPLY, line = SECOND_LINE)),
        )
        assertEquals(listOf(repeated, repeated), calls.replies.drop(1))
    }

    @Test
    fun `a resend is one request however often it is tapped`() = runTest {
        val viewModel: CallViewModel = replyAnswered(failedLine)

        repeat(3) { tap(viewModel, CallIntent.SendAgainTapped) }

        assertEquals(sent.copy(step = Step.Waiting) to 2, viewModel.state.value to calls.replies.size)
    }

    @Test
    fun `a broken reply is not changed, so its resend is the same reply`() = runTest {
        val viewModel: CallViewModel = replyAnswered(failedLine)

        tap(viewModel, CallIntent.ReplyChanged("Never mind."))
        tap(viewModel, CallIntent.StartOverTapped)
        tap(viewModel, CallIntent.SendTapped)

        assertEquals(
            sent.copy(step = Step.Broken(canResend = true)) to 1,
            viewModel.state.value to calls.replies.size,
        )
    }

    @Test
    fun `the line a resend brings goes on with the call`() = runTest {
        val viewModel: CallViewModel = replyAnswered(CallReplyResult.Unreachable)
        lineArrives()

        tap(viewModel, CallIntent.SendAgainTapped)

        assertEquals(secondTurn, viewModel.state.value)
    }

    @Test
    fun `a failed line marks the phrases its reply said`() = runTest {
        val said: CallReplyResult = CallReplyResult.LineFailed(resendsLeft = 1, saidWords = listOf(asked[1].word))

        assertEquals(
            sent.copy(saidWords = setOf(asked[1].word), step = Step.Broken(canResend = true)),
            stateAfter(said),
        )
    }
}
