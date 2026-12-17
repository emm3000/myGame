package com.emm.mygame.feature.account.settings

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Instant

internal val nothingDue: LearnerSnapshot = learnerOn(LearnerNextStep.CaughtUp(text = null))

internal val twoReviewsDue: LearnerSnapshot =
    learnerOn(LearnerNextStep.Reviews(count = 2, readFirst = emptyList(), nextLesson = null))

internal fun learnerOn(nextStep: LearnerNextStep): LearnerSnapshot = LearnerSnapshot(
    lessons = emptyList(),
    texts = emptyList(),
    bandLines = emptyList(),
    retainedWords = null,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = null,
    readAt = Instant.parse("2026-11-25T18:00:00Z"),
)
