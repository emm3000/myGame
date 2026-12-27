package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RunFailure
import java.time.Duration

data class CallEntry(
    val example: ExampleId,
    val prompt: PromptBytes,
    val answer: Outcome<ModelLine>,
    val latency: Duration,
) {
    init {
        require(!latency.isNegative) { "An answer's latency is never negative: $latency" }
    }

    val line: String?
        get() = (answer as? Outcome.Success)?.value?.line

    val requestsLeft: Long?
        get() = when (answer) {
            is Outcome.Success -> answer.value.requestsLeft
            is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.requestsLeft
        }

    val bytesPerToken: Double?
        get() = (answer as? Outcome.Success)?.value?.promptTokens
            ?.takeIf { tokens: Long -> tokens > 0 }
            ?.let { tokens: Long -> prompt.count.toDouble() / tokens }
}
