package com.emm.mygame.ai.run.domain

import java.time.Duration

data class RetryPolicy(val count: Int, val defaultWait: Duration, val longestWait: Duration) {
    init {
        require(!defaultWait.isNegative) { "A retry's wait is never negative: $defaultWait" }
        require(defaultWait <= longestWait) {
            "A run's default retry wait is within its longest: $defaultWait over $longestWait"
        }
    }
}
