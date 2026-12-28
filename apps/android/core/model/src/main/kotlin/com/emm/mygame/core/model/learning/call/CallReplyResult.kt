package com.emm.mygame.core.model.learning.call

import com.emm.mygame.core.model.learning.WordId
import kotlin.time.Instant

sealed interface CallReplyResult {

    data class LineArrived(val line: String, val saidWords: List<WordId>, val isLast: Boolean) : CallReplyResult {

        override fun toString(): String = "LineArrived(saidWords=$saidWords, isLast=$isLast)"
    }

    data class LineFailed(val resendsLeft: Int, val saidWords: List<WordId>) : CallReplyResult

    data class Refused(val fault: ReplyFault) : CallReplyResult

    data class BudgetSpent(val nextAt: Instant) : CallReplyResult

    data object CallOver : CallReplyResult

    data object UnknownCall : CallReplyResult

    data object Unreachable : CallReplyResult
}
