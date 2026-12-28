package com.emm.mygame.feature.learning.call

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.testing.threeCallPhrases
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CallTurnsTest : OngoingCallFixture() {

    @Test
    fun `the first line is on the page, with the phrases the call asks for, and is said after Answer`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        assertEquals(opening to listOf(listOf(FIRST_LINE)), viewModel.state.value to voice.said)
    }

    @Test
    fun `the reply opens once the voice ends`() = runTest {
        val viewModel: CallViewModel = answeredCall()
        voice.startSounding()
        runCurrent()
        val whileSounding: CallUiState = viewModel.state.value

        voice.finish()
        runCurrent()

        assertEquals(listOf(opening, opening.copy(step = Step.Replying)), listOf(whileSounding, viewModel.state.value))
    }

    @Test
    fun `Stop cuts the voice and opens the reply`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        tap(viewModel, CallIntent.StopTapped)

        assertEquals(opening.copy(step = Step.Replying) to false, viewModel.state.value to voice.isSpeaking)
    }

    @Test
    fun `with no en-US voice the line is read and the reply opens`() = runTest {
        voice.hold(canSpeak = false)

        val viewModel: CallViewModel = answeredCall()

        assertEquals(opening.copy(step = Step.Replying), viewModel.state.value)
    }

    @Test
    fun `a voice that turns out to be missing opens the reply`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        voice.hold(canSpeak = false)
        runCurrent()

        assertEquals(opening.copy(step = Step.Replying), viewModel.state.value)
    }

    @Test
    fun `a voice that fails before it sounds opens the reply, with Listen`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        voice.finish()
        runCurrent()

        assertEquals(opening.copy(step = Step.Replying, isLineUnheard = true), viewModel.state.value)
    }

    @Test
    fun `a goodbye the voice failed to say stays on the page to be read or heard again`() = runTest {
        val viewModel: CallViewModel = goodbye()

        viewModel.effects.test {
            voice.finish()
            runCurrent()

            expectNoEvents()
            assertEquals(
                secondTurn.copy(line = GOODBYE, step = Step.Over, isLineUnheard = true),
                viewModel.state.value,
            )
        }
    }

    @Test
    fun `hanging up while Answer is on its way closes the page and starts no call`() = runTest {
        val viewModel: CallViewModel = offeredCall()
        tap(viewModel, CallIntent.AnswerTapped)

        viewModel.effects.test {
            tap(viewModel, CallIntent.HangUpTapped)
            calls.answerCall(CallAnswerResult.Answered(answered))
            runCurrent()

            assertEquals(CallEffect.Left, awaitItem())
            assertEquals(
                CallUiState.Offered(threeCallPhrases(), isAnswering = true) to emptyList<List<String>>(),
                viewModel.state.value to voice.said,
            )
        }
    }

    @Test
    fun `nothing is sent without a tap on Send`() = runTest {
        val viewModel: CallViewModel = openReply()

        tap(viewModel, CallIntent.ReplyChanged(REPLY))
        advanceUntilIdle()

        assertEquals(
            opening.copy(step = Step.Replying, reply = REPLY) to emptyList<Pair<CallId, CallReply>>(),
            viewModel.state.value to calls.replies,
        )
    }

    @Test
    fun `Send sends the reply to this call as its first turn and waits for the next line`() = runTest {
        val viewModel: CallViewModel = openReply()

        sendReply(viewModel)

        assertEquals(
            opening.copy(step = Step.Waiting, reply = REPLY) to
                listOf(answered.id to CallReply(turn = 1, text = REPLY, exchanges = emptyList())),
            viewModel.state.value to calls.replies,
        )
    }

    @Test
    fun `a blank reply cannot be sent`() = runTest {
        val viewModel: CallViewModel = openReply()

        sendReply(viewModel, " \n ")

        assertEquals(
            opening.copy(step = Step.Replying, reply = " \n ") to 0,
            viewModel.state.value to calls.replies.size,
        )
    }

    @Test
    fun `the field takes 300 characters and no more`() = runTest {
        val viewModel: CallViewModel = openReply()

        tap(viewModel, CallIntent.ReplyChanged("a".repeat(301)))

        assertEquals(opening.copy(step = Step.Replying, reply = "a".repeat(300)), viewModel.state.value)
    }

    @Test
    fun `a tap on Send sends one request however often it is tapped`() = runTest {
        val viewModel: CallViewModel = openReply()
        tap(viewModel, CallIntent.ReplyChanged(REPLY))

        viewModel.onIntent(CallIntent.SendTapped)
        viewModel.onIntent(CallIntent.SendTapped)
        tap(viewModel, CallIntent.SendTapped)

        assertEquals(1, calls.replies.size)
    }

    @Test
    fun `Start over clears the reply`() = runTest {
        val viewModel: CallViewModel = openReply()
        tap(viewModel, CallIntent.ReplyChanged(REPLY))

        tap(viewModel, CallIntent.StartOverTapped)

        assertEquals(opening.copy(step = Step.Replying), viewModel.state.value)
    }

    @Test
    fun `a sent reply is not changed while Dana thinks`() = runTest {
        val viewModel: CallViewModel = openReply()
        sendReply(viewModel)

        tap(viewModel, CallIntent.ReplyChanged("Never mind."))
        tap(viewModel, CallIntent.StartOverTapped)

        assertEquals(opening.copy(step = Step.Waiting, reply = REPLY), viewModel.state.value)
    }

    @Test
    fun `each next line is on the page, with an empty reply, and is said after Send`() = runTest {
        val viewModel: CallViewModel = openReply()
        lineArrives()

        sendReply(viewModel)

        assertEquals(
            secondTurn to listOf(listOf(FIRST_LINE), listOf(SECOND_LINE)),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `a phrase is marked as the answer that says so arrives`() = runTest {
        val viewModel: CallViewModel = openReply()
        sendReply(viewModel)
        val whileWaiting: CallUiState = viewModel.state.value

        lineArrives()
        runCurrent()

        assertEquals(
            listOf(emptySet(), setOf(asked.first().word)),
            listOf(whileWaiting, viewModel.state.value).map { state -> (state as CallUiState.Ongoing).saidWords },
        )
    }

    @Test
    fun `each reply carries its turn's number and the conversation so far`() = runTest {
        val viewModel: CallViewModel = openReply()
        lineArrives()
        sendReply(viewModel)
        finishLine()

        sendReply(viewModel, "I'll be there soon.")

        assertEquals(
            answered.id to CallReply(
                turn = 2,
                text = "I'll be there soon.",
                exchanges = listOf(CallExchange(reply = REPLY, line = SECOND_LINE)),
            ),
            calls.replies.last(),
        )
    }

    @Test
    fun `the goodbye takes no reply`() = runTest {
        val viewModel: CallViewModel = goodbye()

        sendReply(viewModel, "Wait!")

        assertEquals(
            secondTurn.copy(line = GOODBYE) to 1,
            viewModel.state.value to calls.replies.size,
        )
    }

    @Test
    fun `Stop at the goodbye cuts the voice and opens the end`() = runTest {
        val viewModel: CallViewModel = goodbye()

        tap(viewModel, CallIntent.StopTapped)

        assertEquals(
            CallUiState.Ended(asked, saidWords = setOf(asked.first().word)) to false,
            viewModel.state.value to voice.isSpeaking,
        )
    }

    @Test
    fun `with no en-US voice the goodbye stays on the page to be read`() = runTest {
        voice.hold(canSpeak = false)
        val viewModel: CallViewModel = answeredCall()
        lineArrives(line = GOODBYE, isLast = true)

        viewModel.effects.test {
            sendReply(viewModel)

            expectNoEvents()
            assertEquals(secondTurn.copy(line = GOODBYE, step = Step.Over), viewModel.state.value)
        }
    }

    @Test
    fun `Hang up closes the page once and stops the voice`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        viewModel.effects.test {
            tap(viewModel, CallIntent.HangUpTapped)
            tap(viewModel, CallIntent.HangUpTapped)

            assertEquals(CallEffect.Left to false, awaitItem() to voice.isSpeaking)
            expectNoEvents()
        }
    }

    @Test
    fun `leaving the page by any other way stops the voice`() = runTest {
        val viewModel: CallViewModel = answeredCall()
        val store = ViewModelStore()
        store.put("call", viewModel)

        store.clear()

        assertEquals(false, voice.isSpeaking)
    }
}
