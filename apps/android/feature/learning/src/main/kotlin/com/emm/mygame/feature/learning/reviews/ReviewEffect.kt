package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.LessonId

sealed interface ReviewEffect {

    data class LessonStarted(val lesson: LessonId) : ReviewEffect

    data object TalkOpened : ReviewEffect
}
