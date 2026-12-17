package com.emm.mygame.core.model.learning.lessons

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot

data class LessonReading(val words: List<LearnerSnapshot.WordReading>, val keptCount: Int)
