package com.emm.mygame.navigation

import com.emm.mygame.Destination
import com.emm.mygame.core.model.holdout.HoldoutCheckWeek
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.placement.PlacementBand

enum class TaskScreen(val shown: Destination) {
    Placement(Destination.Placement),
    HoldoutCheck(Destination.HoldoutCheck(PlacementBand.First, HoldoutCheckWeek.Eighth)),
    Reviews(Destination.Review),
    LessonWords(Destination.LessonWords(LessonId("lesson-1"), walked = emptyList())),
}
