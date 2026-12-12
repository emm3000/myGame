package com.emm.mygame.core.model.learning.overview

import kotlin.time.Instant

fun LearnerSnapshot.nextDueAfter(now: Instant): Instant? = nextDueAt?.takeIf { dueAt: Instant -> dueAt > now }
