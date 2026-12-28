package com.emm.mygame.feature.learning.call

sealed interface CallIntent {

    data object AnswerTapped : CallIntent

    data object RetryTapped : CallIntent

    data object StopTapped : CallIntent

    data class ReplyChanged(val text: String) : CallIntent {

        override fun toString(): String = "ReplyChanged"
    }

    data object StartOverTapped : CallIntent

    data object SendTapped : CallIntent

    data object HangUpTapped : CallIntent
}
