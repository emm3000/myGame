package com.emm.mygame.feature.learning.reviews.sitting

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Instant

internal fun isTalkOfferedAfter(sitting: Sitting, learner: EndAnswer<LearnerSnapshot>, now: Instant): Boolean {
    val read: LearnerSnapshot = (learner as? EndAnswer.Arrived)?.read ?: return false
    val isEveryWordHad: Boolean = sitting.ratedCount > 0 && sitting.missed.isEmpty()
    return isEveryWordHad && !read.hasReviewDueAt(now)
}

private fun LearnerSnapshot.hasReviewDueAt(now: Instant): Boolean {
    val hasOneComeDue: Boolean = nextDueAt?.let { dueAt: Instant -> dueAt <= now } ?: false
    return nextStep is LearnerNextStep.Reviews || hasOneComeDue
}
