package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import java.time.Duration

internal data class TimedAnswer<out T : ModelAnswer>(val answer: Outcome<T>, val latency: Duration) {
    val stoppingFailure: RunFailure?
        get() = (answer as? Outcome.Failure)?.failure?.takeIf { it !is RunFailure.AnswerOffSchema }
}
