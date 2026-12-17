package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId

sealed interface PathNodeId {

    data class Lesson(val lesson: LessonId) : PathNodeId

    data object Reviews : PathNodeId

    data class Text(val text: TextId) : PathNodeId
}
