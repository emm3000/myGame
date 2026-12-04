package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.domain.MinutePacer
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

internal data class RowAnswer(val answer: Outcome<ModelVerdict>, val latency: Duration)

internal class RowAnswers(
    private val run: JudgingRun,
    private val row: ModelLimits,
    private val clock: InstantSource,
    private val model: VerdictModel,
    private val wait: Wait,
) {
    private val pacer: MinutePacer = MinutePacer(row = row, clock = clock)

    fun answerOn(request: VerdictRequest, call: ModelCall): Outcome<RowAnswer> {
        var retriesLeft: Int = run.retryCount
        while (true) {
            val attempt: RowAnswer = when (val attempted = attemptOn(request, call)) {
                is Outcome.Failure -> return attempted
                is Outcome.Success -> attempted.value
            }
            val failure: RunFailure.Retryable = (attempt.answer as? Outcome.Failure)?.failure as? RunFailure.Retryable
                ?: return Outcome.Success(attempt)
            val pause: Duration = waitBefore(failure)
            val giveUp: RunFailure? = when {
                pause > run.longestRetryWait ->
                    RunFailure.RetryWaitPastLongest(failure.model, pause, run.longestRetryWait)
                retriesLeft == 0 -> RunFailure.RetriesSpent(run.retryCount, failure)
                else -> null
            }
            if (giveUp != null) return Outcome.Success(attempt.copy(answer = Outcome.Failure(giveUp)))
            retriesLeft -= 1
            wait.until(clock.instant().plus(pause))
        }
    }

    private fun attemptOn(request: VerdictRequest, call: ModelCall): Outcome<RowAnswer> {
        val reservation: SpendLedger.Reservation = when (val reserved = run.ledger.reserve(row.mostOf(call).tokens)) {
            is Outcome.Failure -> return reserved
            is Outcome.Success -> reserved.value
        }
        val sendAt: Instant = when (val booked = pacer.book(call)) {
            is Outcome.Failure -> return booked
            is Outcome.Success -> booked.value
        }
        wait.until(sendAt)
        val sentAt: Instant = clock.instant()
        val answer: Outcome<ModelVerdict> = model.verdictOn(request)
        val latency: Duration = Duration.between(sentAt, clock.instant())
        val settled: Outcome<Unit> = reservation.settle(usageOf(answer))
        val settledAnswer: Outcome<ModelVerdict> = if (settled is Outcome.Failure) settled else answer
        return Outcome.Success(RowAnswer(answer = settledAnswer, latency = latency))
    }

    private fun waitBefore(retryable: RunFailure.Retryable): Duration = when (retryable) {
        is RunFailure.RateLimited -> retryable.retryAfter ?: run.defaultRetryWait
        is RunFailure.ModelUnreachable -> Duration.ZERO
    }
}

private fun usageOf(answer: Outcome<ModelVerdict>): RequestEnd = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.usage ?: RequestEnd.NoUsage
}
