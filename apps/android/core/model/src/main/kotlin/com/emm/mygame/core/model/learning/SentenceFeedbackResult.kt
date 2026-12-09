package com.emm.mygame.core.model.learning

import kotlin.time.Instant

sealed interface SentenceFeedbackResult {

    data object Natural : SentenceFeedbackResult

    data class Corrected(val correction: String) : SentenceFeedbackResult

    data object Unclear : SentenceFeedbackResult

    data object Unavailable : SentenceFeedbackResult

    data class BudgetSpent(val nextAt: Instant) : SentenceFeedbackResult

    data class Refused(val fault: OwnSentenceFault) : SentenceFeedbackResult
}
