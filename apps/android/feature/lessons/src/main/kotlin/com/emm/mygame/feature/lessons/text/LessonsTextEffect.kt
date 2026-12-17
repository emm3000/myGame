package com.emm.mygame.feature.lessons.text

sealed interface LessonsTextEffect {

    data object AskToRecord : LessonsTextEffect

    data object OpenRecordSettings : LessonsTextEffect
}
