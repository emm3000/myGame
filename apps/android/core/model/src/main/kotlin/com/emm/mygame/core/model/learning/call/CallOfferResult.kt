package com.emm.mygame.core.model.learning.call

sealed interface CallOfferResult {

    data class Offered(val phrases: List<CallPhrase>) : CallOfferResult

    data class Refused(val refusal: CallRefusal) : CallOfferResult

    data object Unreachable : CallOfferResult
}
