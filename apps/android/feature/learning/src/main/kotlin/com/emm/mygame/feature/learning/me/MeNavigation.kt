package com.emm.mygame.feature.learning.me

import com.emm.mygame.feature.learning.words.WordGroup

data class MeNavigation(
    val onSettingsOpen: () -> Unit,
    val onHomeOpen: () -> Unit,
    val onListOpen: (WordGroup) -> Unit,
)
