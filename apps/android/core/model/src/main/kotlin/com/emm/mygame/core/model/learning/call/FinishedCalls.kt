package com.emm.mygame.core.model.learning.call

import kotlin.time.Instant

interface FinishedCalls {

    fun add(finishedAt: Instant)
}
