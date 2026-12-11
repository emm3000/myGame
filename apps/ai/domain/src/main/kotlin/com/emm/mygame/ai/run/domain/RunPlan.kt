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
        val modelLimits: ModelLimits = limits.models[candidate]
            ?: return Outcome.Failure(RunFailure.ModelNotInLimitTable(candidate))
        val requests: List<RequestsAndTokens> = candidateCalls.map(modelLimits::worstCaseOf)
        val largestRequest: RequestsAndTokens = requests.maxBy(RequestsAndTokens::tokens)
        val most: RequestsAndTokens = requests.reduce(RequestsAndTokens::plus) * (retryCount + 1L)
        val refusal: RunFailure? = when {
            modelLimits.perMinute.isPassedBy(largestRequest) ->
                RunFailure.RequestOverMinuteLimit(candidate, largestRequest, modelLimits.perMinute)
            modelLimits.perDay.isPassedBy(candidateCap) ->
                RunFailure.CapOverDayLimit(candidate, candidateCap, modelLimits.perDay)
            most.exceeds(candidateCap) -> RunFailure.OverCap(candidate, most, candidateCap)
            modelLimits.vendor != wired -> RunFailure.VendorNotWired(candidate, modelLimits.vendor)
            else -> null
        }
        return if (refusal == null) Outcome.Success(Admitted(modelLimits, most)) else Outcome.Failure(refusal)
    }

    data class Admitted(val modelLimits: ModelLimits, val most: RequestsAndTokens)
}
