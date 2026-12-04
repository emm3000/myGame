package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.run.domain.Outcome
import java.time.Duration

sealed interface JudgeEntry {
    val draft: Draft
    val isKept: Boolean

    data class GateFailed(override val draft: Draft, val failures: List<String>) : JudgeEntry {
        override val isKept: Boolean = false
    }

    data class Judged(override val draft: Draft, val answer: Outcome<ModelVerdict>, val latency: Duration) :
        JudgeEntry {
        init {
            require(!latency.isNegative) { "An answer's latency is never negative: $latency" }
        }

        override val isKept: Boolean
            get() = answer is Outcome.Success && answer.value.verdict == Verdict.Ok
    }
}
