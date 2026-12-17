package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.ui.LessonPart

sealed interface LessonVisit {

    val lesson: LessonId

    val parts: List<LessonPart>

    data class Study(override val lesson: LessonId) : LessonVisit {
        override val parts: List<LessonPart> = LessonPart.entries
    }

    data class Again(override val lesson: LessonId, val number: Int, val theme: String) : LessonVisit {
        override val parts: List<LessonPart> = listOf(LessonPart.Words, LessonPart.OutLoud)
    }
}
