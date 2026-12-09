package com.emm.mygame.feature.school.text

data class SchoolTextNavigation(
    val onNoTown: () -> Unit,
    val onSchoolOpen: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
