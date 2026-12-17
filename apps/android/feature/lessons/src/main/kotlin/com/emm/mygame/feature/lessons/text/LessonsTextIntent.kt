package com.emm.mygame.feature.lessons.text

import com.emm.mygame.core.ui.ReadingSpan

sealed interface LessonsTextIntent {

    data object ScreenShown : LessonsTextIntent

    data object ScreenHidden : LessonsTextIntent

    data object RetryTapped : LessonsTextIntent

    data class WordTapped(val at: ReadingSpan) : LessonsTextIntent

    data class SayTapped(val sentence: String) : LessonsTextIntent

    data object ListenTapped : LessonsTextIntent

    data object RecordTapped : LessonsTextIntent

    data object StopTapped : LessonsTextIntent

    data object PlayTakeTapped : LessonsTextIntent

    data object RecordSettingsTapped : LessonsTextIntent

    data class RecordAnswered(val isGranted: Boolean) : LessonsTextIntent
}
