package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import java.time.Duration

data class FeedbackEntry(val example: ExampleId, val answer: Outcome<ModelFeedback>, val latency: Duration) {
    init {
        require(!latency.isNegative) { "An answer's latency is never negative: $latency" }
    }
}
