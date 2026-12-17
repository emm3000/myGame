package com.emm.mygame.feature.lessons.words

sealed interface LessonWordsIntent {

    data object ScreenShown : LessonWordsIntent

    data object ScreenHidden : LessonWordsIntent

    data object RetryTapped : LessonWordsIntent

    data object NextWordTapped : LessonWordsIntent

    data object OutLoudTapped : LessonWordsIntent

    data object SaidTapped : LessonWordsIntent

    data class QuietSwitched(val isQuiet: Boolean) : LessonWordsIntent

    data object ListenTapped : LessonWordsIntent

    data object RecordTapped : LessonWordsIntent

    data object StopTapped : LessonWordsIntent

    data object PlayTakeTapped : LessonWordsIntent

    data object RecordSettingsTapped : LessonWordsIntent

    data class RecordAnswered(val isGranted: Boolean) : LessonWordsIntent

    data object OwnSentenceOpened : LessonWordsIntent

    data class OwnSentenceChanged(val text: String) : LessonWordsIntent

    data object CheckSentenceTapped : LessonWordsIntent

    data class SupportTapped(val support: LessonWordsUiState.ShownSupport) : LessonWordsIntent
}
