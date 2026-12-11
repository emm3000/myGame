package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.MinutePacer
import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.domain.usageOf
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

internal class RequestLoop(
    private val modelLimits: ModelLimits,
    private val ledger: SpendLedger,
    private val retries: RetryPolicy,
    private val clock: InstantSource,
    private val wait: Wait,
) {
    private val pacer: MinutePacer = MinutePacer(modelLimits = modelLimits, clock = clock)

    fun <T : ModelAnswer> answerOn(call: ModelCall, send: (ModelLimits) -> Outcome<T>): Outcome<TimedAnswer<T>> {
        var retriesLeft: Int = retries.count
        while (true) {
            val attempt: TimedAnswer<T> = when (val attempted = attemptOn(call, send)) {
                is Outcome.Failure -> return attempted
                is Outcome.Success -> attempted.value
            }
            val failure: RunFailure.Retryable = (attempt.answer as? Outcome.Failure)?.failure as? RunFailure.Retryable
                ?: return Outcome.Success(attempt)
            val pause: Duration = waitBefore(failure)
            val giveUp: RunFailure? = when {
                pause > retries.longestWait ->
                    RunFailure.RetryWaitPastLongest(failure.model, pause, retries.longestWait)
                retriesLeft == 0 -> RunFailure.RetriesSpent(retries.count, failure)
                else -> null
            }
            if (giveUp != null) return Outcome.Success(attempt.copy(answer = Outcome.Failure(giveUp)))
            retriesLeft -= 1
            wait.until(clock.instant().plus(pause))
        }
    }

    private fun <T : ModelAnswer> attemptOn(
        call: ModelCall,
        send: (ModelLimits) -> Outcome<T>,
    ): Outcome<TimedAnswer<T>> {
        val worstCaseTokens: Long = modelLimits.worstCaseOf(call).tokens
        val reservation: SpendLedger.Reservation = when (val reserved = ledger.reserve(worstCaseTokens)) {
            is Outcome.Failure -> return reserved
            is Outcome.Success -> reserved.value
        }
        val sendAt: Instant = when (val booked = pacer.book(call)) {
            is Outcome.Failure -> return booked
            is Outcome.Success -> booked.value
        }
        wait.until(sendAt)
        val sentAt: Instant = clock.instant()
        val answer: Outcome<T> = send(modelLimits)
        val latency: Duration = maxOf(Duration.between(sentAt, clock.instant()), Duration.ZERO)
        val settled: Outcome<Unit> = reservation.settle(usageOf(answer))
        val settledAnswer: Outcome<T> = if (settled is Outcome.Failure) settled else answer
        return Outcome.Success(TimedAnswer(answer = settledAnswer, latency = latency))
    }

    private fun waitBefore(retryable: RunFailure.Retryable): Duration = when (retryable) {
        is RunFailure.RateLimited -> retryable.retryAfter ?: retries.defaultWait
        is RunFailure.ModelUnreachable -> Duration.ZERO
    }
}
