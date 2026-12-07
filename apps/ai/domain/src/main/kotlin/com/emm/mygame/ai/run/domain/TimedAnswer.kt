package com.emm.mygame.ai.run.domain

import java.time.Duration

internal data class TimedAnswer<out T : ModelAnswer>(val answer: Outcome<T>, val latency: Duration) {
    val stoppingFailure: RunFailure?
        get() = (answer as? Outcome.Failure)?.failure?.takeIf { it !is RunFailure.AnswerOffSchema }
}
