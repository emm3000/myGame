package com.emm.mygame.ai.run.domain

data class RunPlan(val candidateCalls: List<ModelCall>, val retryCount: Int, val candidateCap: RequestsAndTokens) {
    init {
        require(candidateCalls.isNotEmpty()) { "A run reads at least one example" }
        require(candidateCalls.all { it.model == candidateCalls.first().model }) {
            "A run's candidate calls name one model"
        }
    }

    private val candidate: ModelId = candidateCalls.first().model

    fun admit(limits: LimitTable, wired: Vendor): Outcome<Admitted> {
        val row: ModelLimits = limits.models[candidate]
            ?: return Outcome.Failure(RunFailure.ModelNotInLimitTable(candidate))
        val requests: List<RequestsAndTokens> = candidateCalls.map(row::mostOf)
        val largestRequest: RequestsAndTokens = requests.maxBy(RequestsAndTokens::tokens)
        val most: RequestsAndTokens = requests.reduce(RequestsAndTokens::plus) * (retryCount + 1L)
        val refusal: RunFailure? = when {
            row.perMinute.isPassedBy(largestRequest) ->
                RunFailure.RequestOverMinuteLimit(candidate, largestRequest, row.perMinute)
            row.perDay.isPassedBy(candidateCap) -> RunFailure.CapOverDayLimit(candidate, candidateCap, row.perDay)
            most.exceeds(candidateCap) -> RunFailure.OverCap(candidate, most, candidateCap)
            row.vendor != wired -> RunFailure.VendorNotWired(candidate, row.vendor)
            else -> null
        }
        return if (refusal == null) Outcome.Success(Admitted(row, most)) else Outcome.Failure(refusal)
    }

    data class Admitted(val row: ModelLimits, val most: RequestsAndTokens)
}
