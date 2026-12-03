package com.emm.mygame.ai.run.domain

import java.time.LocalDate

data class ModelLimits(
    val vendor: Vendor,
    val readOn: LocalDate,
    val perMinute: WindowLimits,
    val perDay: WindowLimits,
    val bytesPerToken: BytesPerToken,
) {
    fun mostOf(call: ModelCall): RequestsAndTokens =
        RequestsAndTokens(requests = 1, tokens = bytesPerToken.tokensIn(call.prompt) + call.maxOutputTokens)

    fun checkStated(model: ModelId, stated: StatedLimits): Outcome<Unit> {
        val isRowStated: Boolean = perDay.requests.isStatedAs(stated.requestsPerDay) &&
            perMinute.tokens.isStatedAs(stated.tokensPerMinute)
        if (isRowStated) return Outcome.Success(Unit)
        val stale = RunFailure.StaleLimits(
            model = model,
            tableRequestsPerDay = perDay.requests,
            statedRequestsPerDay = stated.requestsPerDay,
            tableTokensPerMinute = perMinute.tokens,
            statedTokensPerMinute = stated.tokensPerMinute,
        )
        return Outcome.Failure(stale)
    }
}

private fun Limit.isStatedAs(count: Long): Boolean = (this as? Limit.Of)?.count == count
