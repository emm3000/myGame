package com.emm.mygame.ai.run.domain

interface ModelAnswer {
    val usage: RequestEnd
}

internal fun usageOf(answer: Outcome<ModelAnswer>): RequestEnd = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.usage ?: RequestEnd.NoUsage
}
