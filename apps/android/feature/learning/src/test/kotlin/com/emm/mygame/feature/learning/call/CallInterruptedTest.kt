package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class CallInterruptedTest : OngoingCallFixture() {

    private fun TestScope.waitingAway(): CallViewModel {
        val viewModel: CallViewModel = openReply()
        sendReply(viewModel)
        tap(viewModel, CallIntent.ScreenHidden)
        return viewModel
    }

    private fun TestScope.comeBack(viewModel: CallViewModel) {
        tap(viewModel, CallIntent.ScreenShown)
        advanceUntilIdle()
    }

    @Test
    fun `leaving the app stops Dana's voice`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        tap(viewModel, CallIntent.ScreenHidden)

        assertEquals(false, voice.isSpeaking)
    }

    @Test
    fun `coming back finds the same turn with its text, to be heard again or answered`() = runTest {
        val viewModel: CallViewModel = answeredCall()
        tap(viewModel, CallIntent.ScreenHidden)

        comeBack(viewModel)

        assertEquals(
            opening.copy(step = Step.Replying, isLineUnheard = true) to listOf(listOf(FIRST_LINE)),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `a line whose voice is cut with the app in sight waits with Listen`() = runTest {
        val viewModel: CallViewModel = answeredCall()
        voice.startSounding()
        runCurrent()

        voice.stop()
        runCurrent()

        assertEquals(opening.copy(step = Step.Replying, isLineUnheard = true), viewModel.state.value)
    }

    @Test
    fun `a line that arrives during a real call waits with Listen`() = runTest {
        val viewModel: CallViewModel = openReply()
        realCall.isGoingOn = true
        lineArrives()

        sendReply(viewModel)

        assertEquals(
            secondTurn.copy(step = Step.Replying, isLineUnheard = true) to listOf(listOf(FIRST_LINE)),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `Listen tapped during a real call says the line`() = runTest {
        val viewModel: CallViewModel = openReply()
        realCall.isGoingOn = true
        lineArrives()
        sendReply(viewModel)

        tap(viewModel, CallIntent.ListenTapped)

        assertEquals(secondTurn to listOf(SECOND_LINE), viewModel.state.value to voice.said.last())
    }

    @Test
    fun `leaving the app keeps a reply half written`() = runTest {
        val viewModel: CallViewModel = openReply()
        tap(viewModel, CallIntent.ReplyChanged("My car"))
        tap(viewModel, CallIntent.ScreenHidden)

        comeBack(viewModel)

        assertEquals(opening.copy(step = Step.Replying, reply = "My car"), viewModel.state.value)
    }

    @Test
    fun `a line that arrived meanwhile waits with Listen and is never said by itself`() = runTest {
        val viewModel: CallViewModel = waitingAway()
        lineArrives()
        runCurrent()

        comeBack(viewModel)

        assertEquals(
            secondTurn.copy(step = Step.Replying, isLineUnheard = true) to listOf(listOf(FIRST_LINE)),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `a first line that arrived meanwhile waits with Listen`() = runTest {
        val viewModel: CallViewModel = offeredCall()
        tap(viewModel, CallIntent.AnswerTapped)
        tap(viewModel, CallIntent.ScreenHidden)

        calls.answerCall(CallAnswerResult.Answered(answered))
        runCurrent()

        assertEquals(
            opening.copy(step = Step.Replying, isLineUnheard = true) to emptyList<List<String>>(),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `Listen says the waiting line and then opens the reply with what was written`() = runTest {
        val viewModel: CallViewModel = waitingAway()
        lineArrives()
        comeBack(viewModel)
        tap(viewModel, CallIntent.ReplyChanged("I do."))

        tap(viewModel, CallIntent.ListenTapped)
        val whileSaid: CallUiState = viewModel.state.value
        finishLine()

        assertEquals(
            listOf(secondTurn.copy(reply = "I do."), secondTurn.copy(reply = "I do.", step = Step.Replying)),
            listOf(whileSaid, viewModel.state.value),
        )
        assertEquals(listOf(SECOND_LINE), voice.said.last())
    }

    @Test
    fun `a waiting line answered without Listen waits no more`() = runTest {
        val viewModel: CallViewModel = waitingAway()
        lineArrives()
        comeBack(viewModel)

        sendReply(viewModel, "I do.")

        assertEquals(secondTurn.copy(reply = "I do.", step = Step.Waiting), viewModel.state.value)
    }

    @Test
    fun `with no en-US voice a line that arrived meanwhile is read, with no Listen`() = runTest {
        voice.hold(canSpeak = false)
        val viewModel: CallViewModel = answeredCall()
        sendReply(viewModel)
        tap(viewModel, CallIntent.ScreenHidden)

        lineArrives()
        runCurrent()

        assertEquals(secondTurn.copy(step = Step.Replying), viewModel.state.value)
    }

    @Test
    fun `a line that failed meanwhile keeps the reply to be sent again`() = runTest {
        val viewModel: CallViewModel = waitingAway()
        calls.answerReply(CallReplyResult.Unreachable)

        comeBack(viewModel)

        assertEquals(
            opening.copy(reply = REPLY, step = Step.Broken(canResend = true)) to 1,
            viewModel.state.value to calls.replies.size,
        )
    }

    @Test
    fun `a goodbye that arrived meanwhile waits with Listen`() = runTest {
        val viewModel: CallViewModel = waitingAway()
        lineArrives(line = GOODBYE, isLast = true)

        comeBack(viewModel)

        assertEquals(
            secondTurn.copy(line = GOODBYE, step = Step.Over, isLineUnheard = true),
            viewModel.state.value,
        )
    }

    @Test
    fun `a goodbye cut by leaving the app stays to be heard`() = runTest {
        val viewModel: CallViewModel = goodbye()
        voice.startSounding()

        tap(viewModel, CallIntent.ScreenHidden)

        assertEquals(
            secondTurn.copy(line = GOODBYE, step = Step.Over, isLineUnheard = true),
            viewModel.state.value,
        )
    }

    @Test
    fun `a screen rebuilt changes nothing, however long the line goes on`() = runTest {
        val viewModel: CallViewModel = answeredCall()
        tap(viewModel, CallIntent.ScreenRebuilding)
        advanceTimeBy(300.milliseconds)

        tap(viewModel, CallIntent.ScreenShown)
        advanceTimeBy(1.minutes)

        assertEquals(opening to true, viewModel.state.value to voice.isSpeaking)
    }

    @Test
    fun `a rebuilt screen that never shows stops the voice`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        tap(viewModel, CallIntent.ScreenRebuilding)
        advanceUntilIdle()

        assertEquals(false, voice.isSpeaking)
    }
}
