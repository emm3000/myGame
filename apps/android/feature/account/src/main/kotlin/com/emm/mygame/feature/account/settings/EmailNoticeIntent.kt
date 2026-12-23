package com.emm.mygame.feature.account.settings

sealed interface EmailNoticeIntent {

    data object ScreenShown : EmailNoticeIntent

    data object ScreenHidden : EmailNoticeIntent

    data object RetryTapped : EmailNoticeIntent

    data object ResendTapped : EmailNoticeIntent
}
