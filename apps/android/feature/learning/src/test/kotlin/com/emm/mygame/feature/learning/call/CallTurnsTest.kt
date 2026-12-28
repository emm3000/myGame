package com.emm.mygame.feature.learning.call

import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.ReplyFault
import com.emm.mygame.core.testing.FakeCallRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.threeCallPhrases
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class CallTurnsTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val calls: FakeCallRepository = FakeCallRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val asked: List<CallPhrase> = threeCallPhrases().reversed()

    private val answered: AnsweredCall = AnsweredCall(CallId("call-1"), asked, firstLine = FIRST_LINE)

    private val opening: CallUiState.Ongoing = CallUiState.Ongoing(
        phrases = asked,
        saidWords = emptySet(),
        line = FIRST_LINE,
        reply = "",
        step = Step.Speaking,
    )

    private fun TestScope.answeredCall(): CallViewModel {
        calls.answerOffer(CallOfferResult.Offered(threeCallPhrases()))
        calls.answerCall(CallAnswerResult.Answered(answered))
        val viewModel = CallViewModel(calls, voice)
        runCurrent()
        tap(viewModel, CallIntent.AnswerTapped)
        return viewModel
    }

    private fun TestScope.tap(viewModel: CallViewModel, intent: CallIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun TestScope.finishLine() {
        voice.startSounding()
        runCurrent()
        voice.finish()
        runCurrent()
    }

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
    fun `a voice that fails before it sounds opens the reply`() = runTest {
        val viewModel: CallViewModel = answeredCall()

        voice.finish()
        runCurrent()

        assertEquals(opening.copy(step = Step.Replying), viewModel.state.value)
    }

    @Test
    fun `a goodbye the voice failed to say stays on the page to be read`() = runTest {
        val viewModel: CallViewModel = goodbye()

        viewModel.effects.test {
            voice.finish()
            runCurrent()

            expectNoEvents()
            assertEquals(secondTurn.copy(line = GOODBYE, step = Step.Over), viewModel.state.value)
        }
    }

    @Test
    fun `hanging up while Answer is on its way closes the page and starts no call`() = runTest {
        calls.answerOffer(CallOfferResult.Offered(threeCallPhrases()))
        val viewModel = CallViewModel(calls, voice)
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

    private fun TestScope.openReply(): CallViewModel = answeredCall().also { finishLine() }

    private fun TestScope.sendReply(viewModel: CallViewModel, text: String) {
        tap(viewModel, CallIntent.ReplyChanged(text))
        tap(viewModel, CallIntent.SendTapped)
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

        sendReply(viewModel, REPLY)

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
        sendReply(viewModel, REPLY)

        tap(viewModel, CallIntent.ReplyChanged("Never mind."))
        tap(viewModel, CallIntent.StartOverTapped)

        assertEquals(opening.copy(step = Step.Waiting, reply = REPLY), viewModel.state.value)
    }

    private val secondTurn: CallUiState.Ongoing =
        opening.copy(saidWords = setOf(asked.first().word), line = SECOND_LINE, step = Step.Speaking)

    private fun lineArrives(line: String = SECOND_LINE, isLast: Boolean = false) {
        calls.answerReply(CallReplyResult.LineArrived(line, saidWords = listOf(asked.first().word), isLast = isLast))
    }

    private fun TestScope.goodbye(): CallViewModel {
        val viewModel: CallViewModel = openReply()
        lineArrives(line = GOODBYE, isLast = true)
        sendReply(viewModel, REPLY)
        return viewModel
    }

    @Test
    fun `each next line is on the page, with an empty reply, and is said after Send`() = runTest {
        val viewModel: CallViewModel = openReply()
        lineArrives()

        sendReply(viewModel, REPLY)

        assertEquals(
            secondTurn to listOf(listOf(FIRST_LINE), listOf(SECOND_LINE)),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `a phrase is marked as the answer that says so arrives`() = runTest {
        val viewModel: CallViewModel = openReply()
        sendReply(viewModel, REPLY)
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
        sendReply(viewModel, REPLY)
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
    fun `the page closes once the goodbye was said`() = runTest {
        val viewModel: CallViewModel = goodbye()

        viewModel.effects.test {
            expectNoEvents()
            finishLine()
            assertEquals(CallEffect.Left, awaitItem())
        }
    }

    @Test
    fun `Stop at the goodbye cuts the voice and closes the page`() = runTest {
        val viewModel: CallViewModel = goodbye()

        viewModel.effects.test {
            tap(viewModel, CallIntent.StopTapped)

            assertEquals(CallEffect.Left to false, awaitItem() to voice.isSpeaking)
        }
    }

    @Test
    fun `with no en-US voice the goodbye stays on the page to be read`() = runTest {
        voice.hold(canSpeak = false)
        val viewModel: CallViewModel = answeredCall()
        lineArrives(line = GOODBYE, isLast = true)

        viewModel.effects.test {
            sendReply(viewModel, REPLY)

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
    fun `a line that arrives after Hang up is neither drawn nor said`() = runTest {
        val viewModel: CallViewModel = openReply()
        sendReply(viewModel, REPLY)
        tap(viewModel, CallIntent.HangUpTapped)

        lineArrives()
        runCurrent()

        assertEquals(
            opening.copy(step = Step.Waiting, reply = REPLY) to listOf(listOf(FIRST_LINE)),
            viewModel.state.value to voice.said,
        )
    }

    @Test
    fun `leaving the page by any other way stops the voice`() = runTest {
        val viewModel: CallViewModel = answeredCall()
        val store = ViewModelStore()
        store.put("call", viewModel)

        store.clear()

        assertEquals(false, voice.isSpeaking)
    }

    @Test
    fun `a reply that brings no line closes the page and is not sent again`() = runTest {
        val failures: List<CallReplyResult> = listOf(
            CallReplyResult.LineFailed(resendsLeft = 2, saidWords = emptyList()),
            CallReplyResult.Refused(ReplyFault.NoLetter),
            CallReplyResult.BudgetSpent(nextAt = Instant.parse("2026-12-28T09:00:00Z")),
            CallReplyResult.CallOver,
            CallReplyResult.UnknownCall,
            CallReplyResult.Unreachable,
        )

        failures.forEachIndexed { index: Int, failure: CallReplyResult ->
            val viewModel: CallViewModel = openReply()
            calls.answerReply(failure)
            viewModel.effects.test {
                sendReply(viewModel, REPLY)
                advanceUntilIdle()

                assertEquals(CallEffect.Left to index + 1, awaitItem() to calls.replies.size)
            }
        }
    }

    private companion object {
        const val SECOND_LINE: String = "Okay, and who has the slides?"
        const val GOODBYE: String = "Fine. Call me at two. Bye!"
        const val REPLY: String = "My car broke down."
        const val FIRST_LINE: String = "Finally! What happened?"
    }
}
