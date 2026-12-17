package com.emm.mygame.feature.lessons.text

data class LessonsTextNavigation(
    val onLessonsOpen: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
