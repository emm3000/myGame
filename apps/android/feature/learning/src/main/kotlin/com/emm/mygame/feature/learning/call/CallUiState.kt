package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal
import kotlin.time.Instant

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
        val isLineUnheard: Boolean,
        val reply: String,
        val step: Step,
    ) : CallUiState {

        val isReplyOpen: Boolean
            get() = step == Step.Replying || step == Step.Unreadable

        val canSend: Boolean
            get() = isReplyOpen && reply.isNotBlank()

        val canSendAgain: Boolean
            get() = step == Step.Broken(canResend = true)

        override fun toString(): String = "Ongoing(step=$step, saidWords=$saidWords)"
    }

    data class Ended(val phrases: List<CallPhrase>, val saidWords: Set<WordId>) : CallUiState

    sealed interface Step {

        data object Speaking : Step

        data object Replying : Step

        data object Unreadable : Step

        data object Waiting : Step

        data class Broken(val canResend: Boolean) : Step

        data class BudgetSpent(val nextAt: Instant) : Step

        data object Over : Step
    }
}
