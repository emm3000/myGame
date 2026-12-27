package com.emm.mygame.ai.run.domain

import java.time.Duration

sealed interface RunFailure {
    sealed interface Retryable : RunFailure {
        val model: ModelId
    }

    data class ModelNotInLimitTable(val model: ModelId) : RunFailure

    data class VendorNotWired(val model: ModelId, val vendor: Vendor) : RunFailure

    data class RequestOverMinuteLimit(
        val model: ModelId,
        val request: RequestsAndTokens,
        val perMinute: WindowLimits,
    ) : RunFailure

    data class CapOverDayLimit(val model: ModelId, val cap: RequestsAndTokens, val perDay: WindowLimits) : RunFailure

    data class OverCap(val model: ModelId, val most: RequestsAndTokens, val cap: RequestsAndTokens) : RunFailure

    data class CapReached(val most: RequestsAndTokens, val left: RequestsAndTokens) : RunFailure

    data class UsageAboveReservation(val reservedTokens: Long, val usedTokens: Long) : RunFailure

    data class StaleLimits(
        val model: ModelId,
        val tableRequestsPerDay: Limit,
        val statedRequestsPerDay: Long?,
        val tableTokensPerMinute: Limit,
        val statedTokensPerMinute: Long?,
    ) : RunFailure

    data class KeyMissing(val variable: String) : RunFailure

    data class ServedOtherModel(val requested: ModelId, val served: ModelId) : RunFailure

    data class AnswerOffSchema(
        val model: ModelId,
        val usage: TokenUsage,
        val refused: RefusedGeneration? = null,
        val requestsLeft: Long? = null,
    ) : RunFailure {
        data class RefusedGeneration(val errorCode: String?, val errorMessage: String?, val failedGeneration: String) {
            override fun toString(): String = "RefusedGeneration(errorCode=$errorCode)"
        }
    }

    data class RateLimited(override val model: ModelId, val retryAfter: Duration?) : Retryable

    data class ModelGone(val model: ModelId) : RunFailure

    data class ModelUnreachable(override val model: ModelId) : Retryable

    data class RequestRejected(val model: ModelId, val status: Int, val errorCode: String?) : RunFailure

    data class RetryWaitPastLongest(val model: ModelId, val wait: Duration, val longest: Duration) : RunFailure

    data class RetriesSpent(val retryCount: Int, val last: RunFailure) : RunFailure

    data class PromptUnknown(val id: PromptId) : RunFailure

    data class DatasetUnreadable(val file: String, val reason: String) : RunFailure

    data class RecordUnwritable(val file: String, val reason: String) : RunFailure

    interface FeatureFailure : RunFailure
}
