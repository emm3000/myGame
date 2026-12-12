package com.emm.mygame.core.model.learning.overview

import com.emm.mygame.core.model.learning.LessonId

fun LearnerSnapshot.numberOf(lesson: LessonId): Int =
    lessons.indexOfFirst { held: LearnerSnapshot.Lesson -> held.id == lesson } + 1
