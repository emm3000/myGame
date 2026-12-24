package com.emm.mygame.core.model.voice

import kotlin.time.Duration
import kotlin.time.Instant

data class KeptTalk(val finishedAt: Instant, val firstLength: Duration, val lastLength: Duration)
