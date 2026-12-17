package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.ui.LessonPart

sealed interface LessonVisit {

    val lesson: LessonId

    val lastPart: LessonPart

    data class Study(override val lesson: LessonId) : LessonVisit {
        override val lastPart: LessonPart = LessonPart.Reviews
    }

    data class Again(override val lesson: LessonId, val number: Int, val theme: String) : LessonVisit {
        override val lastPart: LessonPart = LessonPart.OutLoud
    }
}
