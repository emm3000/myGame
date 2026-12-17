package com.emm.mygame.feature.lessons.words

data class LessonWordsNavigation(
    val onReviewsOpen: () -> Unit,
    val onHomeOpen: () -> Unit,
    val onClose: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
