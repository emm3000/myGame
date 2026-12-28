package com.emm.mygame.feature.learning.call

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CallViewModel(private val calls: CallRepository) : ViewModel() {

    private val _state: MutableStateFlow<CallUiState> = MutableStateFlow(CallUiState.Loading)
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    init {
        readOffer()
    }

    fun onIntent(intent: CallIntent) {
        when (intent) {
            CallIntent.AnswerTapped -> answer()
            CallIntent.RetryTapped -> retry()
        }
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
        viewModelScope.launch {
            _state.value = when (val answer: CallAnswerResult = calls.answer()) {
                is CallAnswerResult.Answered -> CallUiState.Answered(answer.call)
                is CallAnswerResult.Refused -> CallUiState.Refused(answer.refusal)
                CallAnswerResult.Unreachable -> CallUiState.Unreachable
            }
        }
    }
}
