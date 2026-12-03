package com.emm.mygame.ai.run.domain

import com.emm.mygame.ai.contentreview.domain.PromptId
import java.time.Duration

sealed interface RunFailure {
    sealed interface WithUsage : RunFailure {
        val usage: RequestEnd
    }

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

    data class CapReached(val most: RequestsAndTokens, val left: RequestsAndTokens) : RunFailure

    data class UsageAboveReservation(val reservedTokens: Long, val usedTokens: Long) : RunFailure

    data object ReservationAlreadySettled : RunFailure

    data class StaleLimits(
        val model: ModelId,
        val tableRequestsPerDay: Limit,
        val statedRequestsPerDay: Long?,
        val tableTokensPerMinute: Limit,
        val statedTokensPerMinute: Long?,
        override val usage: RequestEnd,
    ) : WithUsage

    data class LimitHeaderUnreadable(
        val model: ModelId,
        val header: String,
        val value: String,
        override val usage: RequestEnd,
    ) : WithUsage

    data class KeyMissing(val variable: String) : RunFailure

    data class ServedOtherModel(val requested: ModelId, val served: ModelId, override val usage: RequestEnd) : WithUsage

    data class AnswerOffSchema(val model: ModelId, override val usage: RequestEnd) : WithUsage

    data class RateLimited(val model: ModelId, val retryAfter: Duration?) : RunFailure

    data class ModelGone(val model: ModelId) : RunFailure

    data class ModelUnreachable(val model: ModelId) : RunFailure

    data class RequestRejected(val model: ModelId) : RunFailure

    data class RetryWaitPastLongest(val model: ModelId, val wait: Duration, val longest: Duration) : RunFailure

    data class RetriesSpent(val retryCount: Int, val last: RunFailure) : RunFailure

    data class PlaceholderNotInRow(val placeholder: String) : RunFailure

    data object TemplateBlank : RunFailure

    data class DatasetUnreadable(val file: String, val reason: String) : RunFailure

    data class PromptUnknown(val id: PromptId) : RunFailure

    data class EntryNotInDataset(val example: String) : RunFailure

    data class RecordOfAnotherDataset(
        val recordDataset: String,
        val recordVersion: Int,
        val dataset: String,
        val datasetVersion: Int,
    ) : RunFailure

    data class RecordUnwritable(val file: String, val reason: String) : RunFailure
}
