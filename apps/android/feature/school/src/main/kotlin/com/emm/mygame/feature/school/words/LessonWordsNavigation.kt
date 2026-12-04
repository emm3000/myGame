package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.learning.LessonId

data class LessonWordsNavigation(
    val onNoTown: () -> Unit,
    val onLessonOpen: (LessonId, List<LessonId>) -> Unit,
    val onReviewsOpen: () -> Unit,
    val onDone: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
