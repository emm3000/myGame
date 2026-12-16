package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId

sealed interface TodayEffect {

    data class LessonStarted(val lesson: LessonId) : TodayEffect

    data object AskToRecord : TodayEffect

    data object OpenRecordSettings : TodayEffect
}
