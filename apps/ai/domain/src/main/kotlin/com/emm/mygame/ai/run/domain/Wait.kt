package com.emm.mygame.ai.run.domain

import java.time.Instant

interface Wait {
    fun until(instant: Instant)
}
