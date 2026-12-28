package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal

sealed interface CallUiState {

    data object Loading : CallUiState

    data object Unreachable : CallUiState

    data class Refused(val refusal: CallRefusal) : CallUiState

    data class Offered(val phrases: List<CallPhrase>, val isAnswering: Boolean) : CallUiState

    data class Answered(val call: AnsweredCall) : CallUiState
}
