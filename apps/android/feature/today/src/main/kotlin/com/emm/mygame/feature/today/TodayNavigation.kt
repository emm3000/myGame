package com.emm.mygame.feature.today

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId

data class TodayNavigation(
    val onLessonOpen: (LessonId) -> Unit,
    val onReviewsOpen: () -> Unit,
    val onMapOpen: () -> Unit,
    val onNewsOpen: () -> Unit,
    val onTextOpen: (TextId) -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
