package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.LessonId

data class LessonWordsNavigation(
    val onLessonOpen: (LessonId, List<LessonId>) -> Unit,
    val onReviewsOpen: () -> Unit,
    val onDone: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
