package com.emm.mygame.feature.today

sealed interface TodayEffect {

    data object AskToRecord : TodayEffect

    data object OpenRecordSettings : TodayEffect
}
