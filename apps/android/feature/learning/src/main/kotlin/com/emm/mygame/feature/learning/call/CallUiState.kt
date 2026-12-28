package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal

sealed interface CallUiState {

    val isCallOpen: Boolean
        get() = this is Ongoing || (this as? Offered)?.isAnswering == true

    data object Loading : CallUiState

    data object Unreachable : CallUiState

    data class Refused(val refusal: CallRefusal) : CallUiState

    data class Offered(val phrases: List<CallPhrase>, val isAnswering: Boolean) : CallUiState

    data class Ongoing(
        val phrases: List<CallPhrase>,
        val saidWords: Set<WordId>,
        val line: String,
        val reply: String,
        val step: Step,
    ) : CallUiState {

        override fun toString(): String = "Ongoing(step=$step, saidWords=$saidWords)"
    }

    enum class Step { Speaking, Replying, Waiting, Over }
}
