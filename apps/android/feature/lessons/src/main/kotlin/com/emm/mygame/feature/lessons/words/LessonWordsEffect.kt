package com.emm.mygame.feature.lessons.words

sealed interface LessonWordsEffect {

    data object AskToRecord : LessonWordsEffect

    data object OpenRecordSettings : LessonWordsEffect
}
