package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId

sealed interface PathNode {

    val id: PathNodeId

    data class Lesson(
        val lesson: LessonId,
        val number: Int,
        val theme: String,
        val step: LessonStep,
        val words: List<String>,
        val keptWordCount: Int,
        val action: LessonAction?,
    ) : PathNode {
        override val id: PathNodeId = PathNodeId.Lesson(lesson)
    }

    data class Reviews(val count: Int, val readFirst: LessonId?) : PathNode {
        override val id: PathNodeId = PathNodeId.Reviews
    }

    data class Text(val text: TextId, val title: String) : PathNode {
        override val id: PathNodeId = PathNodeId.Text(text)
    }
}
