package com.emm.mygame.feature.learning.call

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.CallRepository
import com.emm.mygame.core.model.learning.call.REPLY_MAX_LENGTH
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CallViewModel(private val calls: CallRepository, voice: PhoneVoice) : ViewModel() {

    private val _state: MutableStateFlow<CallUiState> = MutableStateFlow(CallUiState.Loading)
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    private val _effects: Channel<CallEffect> = Channel(Channel.BUFFERED)
    val effects: Flow<CallEffect> = _effects.receiveAsFlow()

    private var conversation: Conversation? = null

    private var request: Job? = null

    private var hasLeft: Boolean = false

    private val caller = CallerVoice(voice, viewModelScope)

    init {
        readOffer()
    }

    fun onIntent(intent: CallIntent) {
        when (intent) {
            CallIntent.AnswerTapped -> answer()
            CallIntent.RetryTapped -> retry()
            CallIntent.StopTapped -> stopLine()
            is CallIntent.ReplyChanged -> write(intent.text.take(REPLY_MAX_LENGTH))
            CallIntent.StartOverTapped -> write("")
            CallIntent.SendTapped -> send()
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
        _state.value = firstTurnOf(call)
        caller.say(call.firstLine, onEnd = ::endLine)
    }

    private fun stopLine() {
        caller.stop()
        endLine(wasHeard = true)
    }

    private fun endLine(wasHeard: Boolean) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        if (ongoing.step != CallUiState.Step.Speaking) return
        when {
            conversation?.isOver != true -> _state.value = ongoing.copy(step = CallUiState.Step.Replying)
            wasHeard -> leave()
            else -> _state.value = ongoing.copy(step = CallUiState.Step.Over)
        }
    }

    private fun write(reply: String) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        if (ongoing.step != CallUiState.Step.Replying) return
        _state.value = ongoing.copy(reply = reply)
    }

    private fun send() {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        val held: Conversation = conversation ?: return
        if (ongoing.step != CallUiState.Step.Replying || ongoing.reply.isBlank()) return
        _state.value = ongoing.copy(step = CallUiState.Step.Waiting)
        request = viewModelScope.launch {
            when (val answer: CallReplyResult = calls.send(held.call, held.nextReply(ongoing.reply))) {
                is CallReplyResult.LineArrived -> goOn(held.after(ongoing.reply, answer), answer)
                is CallReplyResult.LineFailed,
                is CallReplyResult.Refused,
                is CallReplyResult.BudgetSpent,
                CallReplyResult.CallOver,
                CallReplyResult.UnknownCall,
                CallReplyResult.Unreachable,
                -> leave()
            }
        }
    }

    private fun goOn(next: Conversation, answer: CallReplyResult.LineArrived) {
        val ongoing: CallUiState.Ongoing = _state.value as? CallUiState.Ongoing ?: return
        conversation = next
        _state.value = ongoing.copy(
            saidWords = answer.saidWords.toSet(),
            line = answer.line,
            reply = "",
            step = CallUiState.Step.Speaking,
        )
        caller.say(answer.line, onEnd = ::endLine)
    }

    private fun hangUp() {
        if (_state.value.isCallOpen) leave()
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
    reply = "",
    step = CallUiState.Step.Speaking,
)
