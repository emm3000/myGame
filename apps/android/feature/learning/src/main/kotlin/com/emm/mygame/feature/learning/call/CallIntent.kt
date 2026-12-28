package com.emm.mygame.feature.learning.call

sealed interface CallIntent {

    data object AnswerTapped : CallIntent

    data object RetryTapped : CallIntent
}
