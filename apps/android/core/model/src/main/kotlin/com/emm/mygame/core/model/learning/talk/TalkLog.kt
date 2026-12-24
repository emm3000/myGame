package com.emm.mygame.core.model.learning.talk

import kotlin.time.Instant

data class TalkLog(val periodStartedAt: Instant?, val finishedAt: List<Instant>)
