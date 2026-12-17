package com.emm.mygame.core.ui

import com.emm.mygame.core.designsystem.text.MyGameLabel

data class LessonPathSteps(val studied: Step, val read: Step, val reviewed: Step, val learned: Step) {

    data class Step(val label: MyGameLabel, val count: MyGameLabel)
}
