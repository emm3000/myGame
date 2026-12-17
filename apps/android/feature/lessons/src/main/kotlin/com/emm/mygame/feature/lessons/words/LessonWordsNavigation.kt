package com.emm.mygame.feature.lessons.words

data class LessonWordsNavigation(
    val onReviewsOpen: () -> Unit,
    val onClose: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
