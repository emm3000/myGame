package com.emm.mygame.ai.run.domain

interface ModelAnswer {
    val usage: TokenUsage
}

internal fun usageOf(answer: Outcome<ModelAnswer>): TokenUsage = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.usage ?: TokenUsage.NoUsage
}
