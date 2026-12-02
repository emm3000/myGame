package com.emm.mygame.ai.run.domain

sealed interface RunFailure {
    data class ModelNotInLimitTable(val model: ModelId) : RunFailure

    data class JudgeIsCandidate(val model: ModelId) : RunFailure

    data class RequestOverMinuteLimit(
        val model: ModelId,
        val request: RequestsAndTokens,
        val perMinute: WindowLimits,
    ) : RunFailure

    data class CapOverDayLimit(val model: ModelId, val cap: RequestsAndTokens, val perDay: WindowLimits) : RunFailure

    data class OverCap(val model: ModelId, val most: RequestsAndTokens, val cap: RequestsAndTokens) : RunFailure

    data object CountOverflows : RunFailure
}
