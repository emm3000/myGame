package com.emm.mygame.feature.learning.talk

sealed interface TalkEffect {

    data object AskToRecord : TalkEffect

    data object OpenRecordSettings : TalkEffect

    data object Left : TalkEffect
}
