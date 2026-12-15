package com.emm.mygame.navigation

import com.emm.mygame.Destination
import com.emm.mygame.core.model.learning.LessonId

enum class TaskScreen(val shown: Destination) {
    Placement(Destination.Placement),
    Reviews(Destination.Review),
    LessonWords(Destination.LessonWords(LessonId("lesson-1"), walked = emptyList())),
}
