package com.emm.mygame.feature.learning.me

sealed interface MeIntent {

    data object ScreenShown : MeIntent

    data object ScreenHidden : MeIntent

    data object RetryTapped : MeIntent
}
