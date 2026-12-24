package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository

data class EndPorts(
    val learner: LearnerRepository,
    val words: LearnerWordsRepository,
    val talks: FinishedTalks,
)
