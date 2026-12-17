package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.WordId

data class ReviewNavigation(
    val onPracticeOpen: (List<WordId>) -> Unit,
    val onHomeOpen: () -> Unit,
    val onClose: () -> Unit,
)
