package com.emm.mygame.feature.school.text

import com.emm.mygame.core.ui.ReadingSpan

sealed interface SchoolTextIntent {

    data object ScreenShown : SchoolTextIntent

    data object ScreenHidden : SchoolTextIntent

    data object RetryTapped : SchoolTextIntent

    data class WordTapped(val at: ReadingSpan) : SchoolTextIntent

    data class SayTapped(val sentence: String) : SchoolTextIntent

    data object ListenTapped : SchoolTextIntent

    data object RecordTapped : SchoolTextIntent

    data object StopTapped : SchoolTextIntent

    data object PlayTakeTapped : SchoolTextIntent

    data object RecordSettingsTapped : SchoolTextIntent

    data class RecordAnswered(val isGranted: Boolean) : SchoolTextIntent
}
