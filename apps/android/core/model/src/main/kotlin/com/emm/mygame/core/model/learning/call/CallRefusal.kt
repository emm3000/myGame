package com.emm.mygame.core.model.learning.call

import kotlin.time.Instant

sealed interface CallRefusal {

    data object TooFewPhrases : CallRefusal

    data class BudgetSpent(val nextAt: Instant) : CallRefusal
}
