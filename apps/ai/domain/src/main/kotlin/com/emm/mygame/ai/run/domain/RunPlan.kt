package com.emm.mygame.ai.run.domain

data class RunPlan(
    val candidateCalls: List<ModelCall>,
    val retryCount: Int,
    val candidateCap: RequestsAndTokens,
    val judge: Judge?,
) {
    data class Judge(val call: ModelCall, val cap: RequestsAndTokens)

    init {
        require(candidateCalls.isNotEmpty()) { "A run reads at least one example" }
        require(candidateCalls.all { it.model == candidateCalls.first().model }) {
            "A run's candidate calls name one model"
        }
        require(retryCount >= 0) { "A retry count is never negative: $retryCount" }
    }

    private val candidate: ModelId = candidateCalls.first().model

    fun admit(limits: LimitTable): Outcome<Map<ModelId, RequestsAndTokens>> {
        if (judge?.call?.model == candidate) return Outcome.Failure(RunFailure.JudgeIsCandidate(candidate))
        val candidateOutcome: Outcome<RequestsAndTokens> = admitted(candidate, candidateCalls, candidateCap, limits)
        val candidateMost: RequestsAndTokens = when (candidateOutcome) {
            is Outcome.Failure -> return candidateOutcome
            is Outcome.Success -> candidateOutcome.value
        }
        val candidateAlone: Map<ModelId, RequestsAndTokens> = mapOf(candidate to candidateMost)
        return if (judge == null) Outcome.Success(candidateAlone) else judgedBeside(candidateAlone, judge, limits)
    }

    private fun judgedBeside(
        candidateAlone: Map<ModelId, RequestsAndTokens>,
        judge: Judge,
        limits: LimitTable,
    ): Outcome<Map<ModelId, RequestsAndTokens>> {
        val judgeCalls: List<ModelCall> = List(candidateCalls.size) { judge.call }
        val judgeOutcome: Outcome<RequestsAndTokens> = admitted(judge.call.model, judgeCalls, judge.cap, limits)
        return when (judgeOutcome) {
            is Outcome.Failure -> judgeOutcome
            is Outcome.Success -> Outcome.Success(candidateAlone + (judge.call.model to judgeOutcome.value))
        }
    }

    private fun admitted(
        model: ModelId,
        calls: List<ModelCall>,
        cap: RequestsAndTokens,
        limits: LimitTable,
    ): Outcome<RequestsAndTokens> {
        val row: ModelLimits = limits.models[model]
            ?: return Outcome.Failure(RunFailure.ModelNotInLimitTable(model))
        val requests: List<RequestsAndTokens> = calls.map(row::mostOf)
        val largestRequest: RequestsAndTokens = requests.maxBy(RequestsAndTokens::tokens)
        val limitRefusal: RunFailure? = limitRefusalOf(model, largestRequest, cap, row)
        if (limitRefusal != null) return Outcome.Failure(limitRefusal)
        return sumUnder(model, requests, cap)
    }

    private fun limitRefusalOf(
        model: ModelId,
        largestRequest: RequestsAndTokens,
        cap: RequestsAndTokens,
        row: ModelLimits,
    ): RunFailure? = when {
        row.perMinute.isPassedBy(largestRequest) ->
            RunFailure.RequestOverMinuteLimit(model, largestRequest, row.perMinute)
        row.perDay.isPassedBy(cap) -> RunFailure.CapOverDayLimit(model, cap, row.perDay)
        else -> null
    }

    private fun sumUnder(
        model: ModelId,
        requests: List<RequestsAndTokens>,
        cap: RequestsAndTokens,
    ): Outcome<RequestsAndTokens> {
        val onePass: RequestsAndTokens = sumOrNull(requests) ?: return Outcome.Failure(RunFailure.CountOverflows)
        val most: RequestsAndTokens = onePass.timesOrNull(retryCount + 1L)
            ?: return Outcome.Failure(RunFailure.CountOverflows)
        return if (most.exceeds(cap)) Outcome.Failure(RunFailure.OverCap(model, most, cap)) else Outcome.Success(most)
    }
}

private fun sumOrNull(requests: List<RequestsAndTokens>): RequestsAndTokens? {
    val noRequests: RequestsAndTokens? = RequestsAndTokens(requests = 0, tokens = 0)
    return requests.fold(noRequests) { sum, request -> sum?.plusOrNull(request) }
}
