package com.emm.mygame.feature.shell

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import kotlin.time.Instant

internal fun learnerOf(
    readAt: Instant,
    nextStep: LearnerNextStep = LearnerNextStep.CaughtUp(text = null),
    retainedWords: LearnerSnapshot.RetainedWords? = null,
): LearnerSnapshot = LearnerSnapshot(
    lessons = emptyList(),
    texts = emptyList(),
    hasBandStarted = false,
    bandLines = emptyList(),
    retainedWords = retainedWords,
    stableWordCount = 0,
    retainedWordCount = 0,
    nextStep = nextStep,
    nextDueAt = null,
    readAt = readAt,
)
