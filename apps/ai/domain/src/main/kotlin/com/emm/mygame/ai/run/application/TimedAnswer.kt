package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import java.time.Duration

internal data class TimedAnswer<out T : ModelAnswer>(val answer: Outcome<T>, val latency: Duration) {
    val step: RunStep
        get() {
            val failure: RunFailure = (answer as? Outcome.Failure)?.failure ?: return RunStep.Continue
            return if (failure is RunFailure.AnswerOffSchema) RunStep.Continue else RunStep.Stop(failure)
        }
}
