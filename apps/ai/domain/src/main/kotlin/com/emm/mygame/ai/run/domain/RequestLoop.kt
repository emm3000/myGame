package com.emm.mygame.ai.run.domain

import java.time.Duration
import java.time.Instant
import java.time.InstantSource

internal class RequestLoop(
    private val row: ModelLimits,
    private val ledger: SpendLedger,
    private val retryCount: Int,
    private val defaultRetryWait: Duration,
    private val longestRetryWait: Duration,
    private val clock: InstantSource,
    private val wait: Wait,
) {
    private val pacer: MinutePacer = MinutePacer(row = row, clock = clock)

    fun <T : ModelAnswer> answerOn(call: ModelCall, send: () -> Outcome<T>): Outcome<TimedAnswer<T>> {
        var retriesLeft: Int = retryCount
        while (true) {
            val attempt: TimedAnswer<T> = when (val attempted = attemptOn(call, send)) {
                is Outcome.Failure -> return attempted
                is Outcome.Success -> attempted.value
            }
            val failure: RunFailure.Retryable = (attempt.answer as? Outcome.Failure)?.failure as? RunFailure.Retryable
                ?: return Outcome.Success(attempt)
            val pause: Duration = waitBefore(failure)
            val giveUp: RunFailure? = when {
                pause > longestRetryWait -> RunFailure.RetryWaitPastLongest(failure.model, pause, longestRetryWait)
                retriesLeft == 0 -> RunFailure.RetriesSpent(retryCount, failure)
                else -> null
            }
            if (giveUp != null) return Outcome.Success(attempt.copy(answer = Outcome.Failure(giveUp)))
            retriesLeft -= 1
            wait.until(clock.instant().plus(pause))
        }
    }

    private fun <T : ModelAnswer> attemptOn(call: ModelCall, send: () -> Outcome<T>): Outcome<TimedAnswer<T>> {
        val reservation: SpendLedger.Reservation = when (val reserved = ledger.reserve(row.mostOf(call).tokens)) {
            is Outcome.Failure -> return reserved
            is Outcome.Success -> reserved.value
        }
        val sendAt: Instant = when (val booked = pacer.book(call)) {
            is Outcome.Failure -> return booked
            is Outcome.Success -> booked.value
        }
        wait.until(sendAt)
        val sentAt: Instant = clock.instant()
        val answer: Outcome<T> = send()
        val latency: Duration = maxOf(Duration.between(sentAt, clock.instant()), Duration.ZERO)
        val settled: Outcome<Unit> = reservation.settle(usageOf(answer))
        val settledAnswer: Outcome<T> = if (settled is Outcome.Failure) settled else answer
        return Outcome.Success(TimedAnswer(answer = settledAnswer, latency = latency))
    }

    private fun waitBefore(retryable: RunFailure.Retryable): Duration = when (retryable) {
        is RunFailure.RateLimited -> retryable.retryAfter ?: defaultRetryWait
        is RunFailure.ModelUnreachable -> Duration.ZERO
    }
}

private fun usageOf(answer: Outcome<ModelAnswer>): RequestEnd = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.usage ?: RequestEnd.NoUsage
}
