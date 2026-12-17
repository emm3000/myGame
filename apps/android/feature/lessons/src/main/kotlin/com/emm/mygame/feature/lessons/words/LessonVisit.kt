package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.ui.LessonPart

sealed interface LessonVisit {

    val firstPart: LessonPart

    val lastPart: LessonPart

    sealed interface OfLesson : LessonVisit {

        val lesson: LessonId

        override val firstPart: LessonPart
            get() = LessonPart.Words
    }

    data class Study(override val lesson: LessonId) : OfLesson {
        override val lastPart: LessonPart = LessonPart.Reviews
    }

    data class Again(override val lesson: LessonId, val number: Int, val theme: String) : OfLesson {
        override val lastPart: LessonPart = LessonPart.OutLoud
    }

    data object Practice : LessonVisit {
        override val firstPart: LessonPart = LessonPart.OutLoud
        override val lastPart: LessonPart = LessonPart.OutLoud
    }

    data class PracticeMissed(val words: List<WordId>) : LessonVisit {
        override val firstPart: LessonPart = LessonPart.OutLoud
        override val lastPart: LessonPart = LessonPart.OutLoud
    }
}
