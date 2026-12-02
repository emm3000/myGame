package com.emm.mygame.ai.run.domain

data class RunPlan(
    val exampleCount: Int,
    val retryCount: Int,
    val candidate: ModelCall,
    val candidateCap: RequestsAndTokens,
    val judge: ModelCall,
    val judgeCap: RequestsAndTokens,
) {
    init {
        require(exampleCount > 0) { "A run reads at least one example: $exampleCount" }
        require(retryCount >= 0) { "A retry count is never negative: $retryCount" }
    }

    fun admit(limits: LimitTable): Outcome<Map<ModelId, RequestsAndTokens>> {
        if (judge.model == candidate.model) return Outcome.Failure(RunFailure.JudgeIsCandidate(judge.model))
        val candidateOutcome: Outcome<RequestsAndTokens> = admitted(candidate, candidateCap, limits)
        val candidateMost: RequestsAndTokens = when (candidateOutcome) {
            is Outcome.Failure -> return candidateOutcome
            is Outcome.Success -> candidateOutcome.value
        }
        val judgeOutcome: Outcome<RequestsAndTokens> = admitted(judge, judgeCap, limits)
        val judgeMost: RequestsAndTokens = when (judgeOutcome) {
            is Outcome.Failure -> return judgeOutcome
            is Outcome.Success -> judgeOutcome.value
        }
        return Outcome.Success(mapOf(candidate.model to candidateMost, judge.model to judgeMost))
    }

    private fun admitted(call: ModelCall, cap: RequestsAndTokens, limits: LimitTable): Outcome<RequestsAndTokens> {
        val row: ModelLimits = limits.models[call.model]
            ?: return Outcome.Failure(RunFailure.ModelNotInLimitTable(call.model))
        val oneRequest: RequestsAndTokens = row.mostOf(call)
        val limitRefusal: RunFailure? = limitRefusalOf(call.model, oneRequest, cap, row)
        if (limitRefusal != null) return Outcome.Failure(limitRefusal)
        return sumUnder(call.model, oneRequest, cap)
    }

    private fun limitRefusalOf(
        model: ModelId,
        oneRequest: RequestsAndTokens,
        cap: RequestsAndTokens,
        row: ModelLimits,
    ): RunFailure? = when {
        row.perMinute.isPassedBy(oneRequest) -> RunFailure.RequestOverMinuteLimit(model, oneRequest, row.perMinute)
        row.perDay.isPassedBy(cap) -> RunFailure.CapOverDayLimit(model, cap, row.perDay)
        else -> null
    }

    private fun sumUnder(
        model: ModelId,
        oneRequest: RequestsAndTokens,
        cap: RequestsAndTokens,
    ): Outcome<RequestsAndTokens> {
        val callCount: Long = exampleCount * (retryCount + 1L)
        val most: RequestsAndTokens = oneRequest.timesOrNull(callCount)
            ?: return Outcome.Failure(RunFailure.CountOverflows)
        return if (most.exceeds(cap)) Outcome.Failure(RunFailure.OverCap(model, most, cap)) else Outcome.Success(most)
    }
}
