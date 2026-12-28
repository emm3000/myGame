package com.emm.mygame.core.model.learning.call

sealed interface CallAnswerResult {

    data class Answered(val call: AnsweredCall) : CallAnswerResult

    data class Refused(val refusal: CallRefusal) : CallAnswerResult

    data object Unreachable : CallAnswerResult
}
