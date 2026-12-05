package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.MinutePacer
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class RunSentenceFeedback(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val answering: AnswerSentence,
    private val wait: Wait,
    private val recorder: FeedbackRecorder,
) {
    fun execute(run: SentenceFeedbackRun, onAdmitted: (RunHeader) -> Unit): Outcome<FeedbackRecord> {
        val plan = RunPlan(
            candidateCalls = run.dataset.examples.map { example: FeedbackExample ->
                run.candidate.callOn(example.sentence)
            },
            retryCount = run.retryCount,
            candidateCap = run.ledger.cap,
        )
        val candidateMost: RequestsAndTokens = when (val admitted = plan.admit(limits, answering.vendor)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val header: RunHeader = headerOf(run, candidateMost)
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(run, header)
    }

    private fun entriesRecorded(run: SentenceFeedbackRun, header: RunHeader): Outcome<FeedbackRecord> {
        val answers = ExampleAnswers(run = run, row = limits.models.getValue(run.candidate.model))
        val entries: MutableList<FeedbackEntry> = mutableListOf()
        for (example: FeedbackExample in run.dataset.examples) {
            val entry: FeedbackEntry = when (val answered = answers.entryOn(example)) {
                is Outcome.Failure -> return ended(FeedbackRecord(header, entries, RunEnd.Stopped(answered.failure)))
                is Outcome.Success -> answered.value
            }
            val recordedEntry: Outcome<Unit> = recorder.recordEntry(entry)
            if (recordedEntry is Outcome.Failure) return recordedEntry
            entries += entry
        }
        return ended(FeedbackRecord(header, entries, RunEnd.Complete))
    }

    private fun ended(record: FeedbackRecord): Outcome<FeedbackRecord> {
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(record.end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(record)
    }

    private fun headerOf(run: SentenceFeedbackRun, candidateMost: RequestsAndTokens): RunHeader = RunHeader(
        candidate = run.candidate.model,
        prompt = run.candidate.prompt.id,
        start = clock.instant(),
        dataset = run.dataset.id,
        parameters = run.candidate.parameters,
        candidateCap = run.ledger.cap,
        candidateMost = candidateMost,
    )

    private inner class ExampleAnswers(private val run: SentenceFeedbackRun, private val row: ModelLimits) {
        private val pacer: MinutePacer = MinutePacer(row = row, clock = clock)

        fun entryOn(example: FeedbackExample): Outcome<FeedbackEntry> {
            var retriesLeft: Int = run.retryCount
            while (true) {
                val entry: FeedbackEntry = when (val attempted = attemptOn(example)) {
                    is Outcome.Failure -> return attempted
                    is Outcome.Success -> attempted.value
                }
                val retry: AfterAnswer.RetryAfter = when (val next: AfterAnswer = afterAnswer(entry, run)) {
                    is AfterAnswer.Done -> return next.outcome
                    is AfterAnswer.RetryAfter -> next
                }
                if (retriesLeft == 0) return Outcome.Failure(RunFailure.RetriesSpent(run.retryCount, retry.failure))
                retriesLeft -= 1
                wait.until(clock.instant().plus(retry.wait))
            }
        }

        private fun attemptOn(example: FeedbackExample): Outcome<FeedbackEntry> {
            val call: ModelCall = run.candidate.callOn(example.sentence)
            val mostTokens: Long = row.mostOf(call).tokens
            val reservation: SpendLedger.Reservation = when (val reserved = run.ledger.reserve(mostTokens)) {
                is Outcome.Failure -> return reserved
                is Outcome.Success -> reserved.value
            }
            val sendAt: Instant = when (val booked = pacer.book(call)) {
                is Outcome.Failure -> return booked
                is Outcome.Success -> booked.value
            }
            wait.until(sendAt)
            val sentAt: Instant = clock.instant()
            val answer: Outcome<ModelFeedback> = answering.execute(run.candidate, example.sentence)
            val entry = FeedbackEntry(example.id, answer, Duration.between(sentAt, clock.instant()))
            val settled: Outcome<Unit> = reservation.settle(usageOf(answer))
            return if (settled is Outcome.Failure) settled else Outcome.Success(entry)
        }
    }
}

internal fun usageOf(answer: Outcome<ModelFeedback>): RequestEnd = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.usage ?: RequestEnd.NoUsage
}

private sealed interface AfterAnswer {
    data class Done(val outcome: Outcome<FeedbackEntry>) : AfterAnswer

    data class RetryAfter(val wait: Duration, val failure: RunFailure) : AfterAnswer
}

private fun afterAnswer(entry: FeedbackEntry, run: SentenceFeedbackRun): AfterAnswer =
    when (val answer = entry.answer) {
        is Outcome.Success -> AfterAnswer.Done(Outcome.Success(entry))
        is Outcome.Failure -> afterFailure(entry, answer.failure, run)
    }

private fun afterFailure(entry: FeedbackEntry, failure: RunFailure, run: SentenceFeedbackRun): AfterAnswer {
    if (failure is RunFailure.AnswerOffSchema) return AfterAnswer.Done(Outcome.Success(entry))
    if (failure !is RunFailure.Retryable) return AfterAnswer.Done(Outcome.Failure(failure))
    val wait: Duration = when (failure) {
        is RunFailure.RateLimited -> failure.retryAfter ?: run.defaultRetryWait
        is RunFailure.ModelUnreachable -> Duration.ZERO
    }
    if (wait <= run.longestRetryWait) return AfterAnswer.RetryAfter(wait = wait, failure = failure)
    return AfterAnswer.Done(Outcome.Failure(RunFailure.RetryWaitPastLongest(failure.model, wait, run.longestRetryWait)))
}
