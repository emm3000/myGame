package com.emm.mygame.feature.learning.tab

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.TextId

data class ReviewTabNavigation(
    val onReviewsOpen: () -> Unit,
    val onTalkOpen: () -> Unit,
    val onPracticeOpen: () -> Unit,
    val onLessonOpen: (LessonId) -> Unit,
    val onTextOpen: (TextId) -> Unit,
    val onHomeOpen: () -> Unit,
)
