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

    fun checkStated(model: ModelId, stated: StatedLimits, usage: RequestEnd): Outcome<Unit> {
        val isRowConfirmed: Boolean = perDay.requests.isConfirmedBy(stated.requestsPerDay) &&
            perMinute.tokens.isConfirmedBy(stated.tokensPerMinute)
        if (isRowConfirmed) return Outcome.Success(Unit)
        val stale = RunFailure.StaleLimits(
            model = model,
            tableRequestsPerDay = perDay.requests,
            statedRequestsPerDay = stated.requestsPerDay,
            tableTokensPerMinute = perMinute.tokens,
            statedTokensPerMinute = stated.tokensPerMinute,
            usage = usage,
        )
        return Outcome.Failure(stale)
    }
}

private fun Limit.isConfirmedBy(count: Long?): Boolean = count == null || (this as? Limit.Of)?.count == count
