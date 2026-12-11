package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import java.time.Duration

data class ReviewEntry(val example: ExampleId, val answer: Outcome<ModelVerdict>, val latency: Duration) {
    init {
        require(!latency.isNegative) { "An answer's latency is never negative: $latency" }
    }
}
