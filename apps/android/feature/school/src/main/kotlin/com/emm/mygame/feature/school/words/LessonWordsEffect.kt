package com.emm.mygame.feature.school.words

sealed interface LessonWordsEffect {

    data object AskToRecord : LessonWordsEffect

    data object OpenRecordSettings : LessonWordsEffect
}
