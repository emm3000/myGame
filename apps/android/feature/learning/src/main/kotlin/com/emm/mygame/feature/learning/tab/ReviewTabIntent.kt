package com.emm.mygame.feature.learning.tab

sealed interface ReviewTabIntent {

    data object ScreenShown : ReviewTabIntent

    data object ScreenHidden : ReviewTabIntent

    data object RetryTapped : ReviewTabIntent
}
