package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.testing.FakeCallRepository
import com.emm.mygame.core.testing.FakeFinishedCalls
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeRealCall
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.TestClock
import com.emm.mygame.core.testing.threeCallPhrases
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import org.junit.Rule
import kotlin.time.Instant

abstract class OngoingCallFixture {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    protected val calls: FakeCallRepository = FakeCallRepository()

    protected val finishedCalls: FakeFinishedCalls = FakeFinishedCalls()

    protected val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    protected val realCall: FakeRealCall = FakeRealCall()

    protected val callAt: Instant = Instant.parse("2026-12-28T15:00:00Z")

    protected val asked: List<CallPhrase> = threeCallPhrases().reversed()

    protected val answered: AnsweredCall = AnsweredCall(CallId("call-1"), asked, firstLine = FIRST_LINE)

    protected val opening: CallUiState.Ongoing = CallUiState.Ongoing(
        phrases = asked,
        saidWords = emptySet(),
        line = FIRST_LINE,
        isLineUnheard = false,
        reply = "",
        step = Step.Speaking,
    )

    protected val secondTurn: CallUiState.Ongoing =
        opening.copy(saidWords = setOf(asked.first().word), line = SECOND_LINE, step = Step.Speaking)

    protected fun TestScope.offeredCall(): CallViewModel {
        calls.answerOffer(CallOfferResult.Offered(threeCallPhrases()))
        val viewModel = CallViewModel(calls, finishedCalls, voice, realCall, TestClock(testScheduler, callAt))
        runCurrent()
        return viewModel
    }

    protected fun TestScope.answeredCall(): CallViewModel {
        calls.answerCall(CallAnswerResult.Answered(answered))
        val viewModel: CallViewModel = offeredCall()
        tap(viewModel, CallIntent.AnswerTapped)
        return viewModel
    }

    protected fun TestScope.tap(viewModel: CallViewModel, intent: CallIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    protected fun TestScope.finishLine() {
        voice.startSounding()
        runCurrent()
        voice.finish()
        runCurrent()
    }

    protected fun TestScope.openReply(): CallViewModel = answeredCall().also { finishLine() }

    protected fun TestScope.sendReply(viewModel: CallViewModel, text: String = REPLY) {
        tap(viewModel, CallIntent.ReplyChanged(text))
        tap(viewModel, CallIntent.SendTapped)
    }

    protected fun lineArrives(line: String = SECOND_LINE, isLast: Boolean = false) {
        calls.answerReply(CallReplyResult.LineArrived(line, saidWords = listOf(asked.first().word), isLast = isLast))
    }

    protected fun TestScope.goodbye(): CallViewModel {
        val viewModel: CallViewModel = openReply()
        lineArrives(line = GOODBYE, isLast = true)
        sendReply(viewModel)
        return viewModel
    }

    protected companion object {
        const val FIRST_LINE: String = "Finally! What happened?"
        const val SECOND_LINE: String = "Okay, and who has the slides?"
        const val GOODBYE: String = "Fine. Call me at two. Bye!"
        const val REPLY: String = "My car broke down."
    }
}
