package com.emm.mygame.feature.learning.call

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.CallRepository
import com.emm.mygame.core.model.learning.call.FinishedCalls
import com.emm.mygame.core.model.learning.call.REPLY_MAX_LENGTH
import com.emm.mygame.core.model.learning.call.ReplyFault
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.model.voice.RealCall
import com.emm.mygame.feature.learning.call.CallUiState.Step
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

class CallViewModel(
    private val calls: CallRepository,
    private val finishedCalls: FinishedCalls,
    voice: PhoneVoice,
    realCall: RealCall,
    private val clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<CallUiState> = MutableStateFlow(CallUiState.Loading)
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    private val _effects: Channel<CallEffect> = Channel(Channel.BUFFERED)
    val effects: Flow<CallEffect> = _effects.receiveAsFlow()

    private var conversation: Conversation? = null

    private var request: Job? = null

    private var hasLeft: Boolean = false

    private val caller = CallerVoice(voice, viewModelScope)

    private val presence = ScreenPresence(viewModelScope, realCall, onHidden = ::cutLine)

    init {
        readOffer()
    }

    fun onIntent(intent: CallIntent) {
        when (intent) {
            CallIntent.AnswerTapped -> answer()
            CallIntent.RetryTapped -> retry()
            CallIntent.ScreenShown -> presence.show()
            CallIntent.ScreenHidden -> presence.hide()
            CallIntent.ScreenRebuilding -> presence.awaitRebuiltScreen()
            CallIntent.StopTapped -> stopLine()
            CallIntent.ListenTapped -> listen()
            CallIntent.SendAgainTapped -> askForLine(CallUiState.Ongoing::canSendAgain)
            is CallIntent.ReplyChanged -> write(intent.text.take(REPLY_MAX_LENGTH))
            CallIntent.StartOverTapped -> write("")
            CallIntent.SendTapped -> askForLine(CallUiState.Ongoing::canSend)
            CallIntent.HangUpTapped -> hangUp()
        }
    }

    override fun onCleared() {
        caller.stop()
    }

    private fun retry() {
        if (_state.value != CallUiState.Unreachable) return
        _state.value = CallUiState.Loading
        readOffer()
    }

    private fun readOffer() {
        viewModelScope.launch {
            _state.value = when (val offer: CallOfferResult = calls.readOffer()) {
                is CallOfferResult.Offered -> CallUiState.Offered(offer.phrases, isAnswering = false)
                is CallOfferResult.Refused -> CallUiState.Refused(offer.refusal)
                CallOfferResult.Unreachable -> CallUiState.Unreachable
            }
        }
    }

    private fun answer() {
        val offered: CallUiState.Offered = _state.value as? CallUiState.Offered ?: return
        if (offered.isAnswering) return
        _state.value = offered.copy(isAnswering = true)
        request = viewModelScope.launch {
            when (val answer: CallAnswerResult = calls.answer()) {
                is CallAnswerResult.Answered -> begin(answer.call)
                is CallAnswerResult.Refused -> _state.value = CallUiState.Refused(answer.refusal)
                CallAnswerResult.Unreachable -> _state.value = CallUiState.Unreachable
            }
        }
    }

    private fun begin(call: AnsweredCall) {
        conversation = Conversation(call.id, exchanges = emptyList(), isOver = false)
        deliverLine(firstTurnOf(call))
    }

    private fun deliverLine(turn: CallUiState.Ongoing) {
        if (presence.isFreeToHear) return sayLine(turn)
        _state.value = turn.leftUnheard(conversation, caller.canSpeak)
    }

    private fun sayLine(turn: CallUiState.Ongoing) {
        _state.value = turn.copy(step = Step.Speaking, isLineUnheard = false)
        caller.say(turn.line, onEnd = ::endLine)
    }

    private fun cutLine() {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        if (ongoing.step != Step.Speaking) return
        caller.stop()
        endLine(wasHeard = false)
    }

    private fun listen() {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        if (ongoing.isLineUnheard) sayLine(ongoing)
    }

    private fun stopLine() {
        caller.stop()
        endLine(wasHeard = true)
    }

    private fun endLine(wasHeard: Boolean) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        if (ongoing.step != Step.Speaking) return
        when {
            !wasHeard -> _state.value = ongoing.leftUnheard(conversation, caller.canSpeak)
            conversation?.isOver == true -> end(ongoing)
            else -> _state.value = ongoing.copy(step = Step.Replying)
        }
    }

    private fun write(reply: String) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        if (ongoing.isReplyOpen) _state.value = ongoing.copy(reply = reply, step = Step.Replying)
    }

    private fun askForLine(isAsked: (CallUiState.Ongoing) -> Boolean) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        val held: Conversation = conversation ?: return
        if (!isAsked(ongoing)) return
        val waiting: CallUiState.Ongoing = ongoing.copy(step = Step.Waiting, isLineUnheard = false)
        _state.value = waiting
        request = viewModelScope.launch {
            when (val answer: CallReplyResult = calls.send(held.call, held.nextReply(ongoing.reply))) {
                is CallReplyResult.LineArrived -> goOn(held.after(ongoing.reply, answer), answer)
                is CallReplyResult.LineFailed -> _state.value = waiting.copy(
                    saidWords = answer.saidWords.toSet(),
                    step = Step.Broken(canResend = answer.resendsLeft > 0),
                )
                is CallReplyResult.Refused -> _state.value = waiting.copy(step = stepAfter(answer.fault))
                is CallReplyResult.BudgetSpent ->
                    _state.value = waiting.copy(step = Step.BudgetSpent(answer.nextAt))
                CallReplyResult.CallOver, CallReplyResult.UnknownCall ->
                    _state.value = waiting.copy(step = Step.Broken(canResend = false))
                CallReplyResult.Unreachable -> _state.value = waiting.copy(step = Step.Broken(canResend = true))
            }
        }
    }

    private fun goOn(next: Conversation, answer: CallReplyResult.LineArrived) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        conversation = next
        if (answer.isLast) finishedCalls.add(clock.now())
        deliverLine(ongoing.copy(saidWords = answer.saidWords.toSet(), line = answer.line, reply = ""))
    }

    private fun hangUp() {
        if (!_state.value.isCallOpen) return
        val ongoing: CallUiState.Ongoing? = _state.value as? CallUiState.Ongoing
        if (ongoing == null || !ongoing.hasReplied(conversation)) leave() else end(ongoing)
    }

    private fun end(ongoing: CallUiState.Ongoing) {
        conversation = null
        _state.value = CallUiState.Ended(ongoing.phrases, ongoing.saidWords)
        caller.stop()
        request?.cancel()
    }

    private fun leave() {
        if (hasLeft) return
        hasLeft = true
        conversation = null
        caller.stop()
        _effects.trySend(CallEffect.Left)
        request?.cancel()
    }
}

private fun firstTurnOf(call: AnsweredCall): CallUiState.Ongoing = CallUiState.Ongoing(
    phrases = call.phrases,
    saidWords = emptySet(),
    line = call.firstLine,
    isLineUnheard = false,
    reply = "",
    step = Step.Speaking,
)

private fun stepAfter(fault: ReplyFault): Step = when (fault) {
    ReplyFault.Blank, ReplyFault.TooLong, ReplyFault.NoLetter, ReplyFault.NotLatin -> Step.Unreadable
    ReplyFault.OutOfTurn -> Step.Broken(canResend = false)
}

private fun CallUiState.Ongoing.leftUnheard(conversation: Conversation?, canSpeak: Boolean): CallUiState.Ongoing =
    copy(step = if (conversation?.isOver == true) Step.Over else Step.Replying, isLineUnheard = canSpeak)

private fun CallUiState.Ongoing.hasReplied(conversation: Conversation?): Boolean =
    conversation?.hasExchanges == true || step == Step.Waiting || step is Step.Broken
