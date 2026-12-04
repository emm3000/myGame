package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.Example
import com.emm.mygame.ai.contentreview.domain.ExampleId
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunEntry
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.contentreview.domain.RunRecord
import com.emm.mygame.ai.contentreview.domain.RunRecorder
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.MinutePacer
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class RunContentReview(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: VerdictModel,
    private val wait: Wait,
    private val recorder: RunRecorder,
) {
    fun execute(run: ContentReviewRun, onAdmitted: (RunHeader) -> Unit): Outcome<RunRecord> {
        val requests: List<ExampleRequest> = run.dataset.examples.map { example: Example -> requestOn(run, example) }
        val plan = RunPlan(
            candidateCalls = requests.map(ExampleRequest::call),
            retryCount = run.retryCount,
            candidateCap = run.ledger.cap,
        )
        val candidateMost: RequestsAndTokens = when (val admitted = plan.admit(limits, model.vendor)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val header: RunHeader = headerOf(run, candidateMost)
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(run, header, requests)
    }

    private fun entriesRecorded(
        run: ContentReviewRun,
        header: RunHeader,
        requests: List<ExampleRequest>,
    ): Outcome<RunRecord> {
        val answers = ExampleAnswers(run = run, row = limits.models.getValue(run.candidate))
        val entries: MutableList<RunEntry> = mutableListOf()
        for (request: ExampleRequest in requests) {
            val entry: RunEntry = when (val answered = answers.entryOn(request)) {
                is Outcome.Failure -> return ended(RunRecord(header, entries, RunEnd.Stopped(answered.failure)))
                is Outcome.Success -> answered.value
            }
            val recordedEntry: Outcome<Unit> = recorder.recordEntry(entry)
            if (recordedEntry is Outcome.Failure) return recordedEntry
            entries += entry
        }
        return ended(RunRecord(header, entries, RunEnd.Complete))
    }

    private fun ended(record: RunRecord): Outcome<RunRecord> {
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(record.end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(record)
    }

    private fun headerOf(run: ContentReviewRun, candidateMost: RequestsAndTokens): RunHeader = RunHeader(
        candidate = run.candidate,
        prompt = run.prompt.id,
        start = clock.instant(),
        dataset = run.dataset.id,
        parameters = run.parameters,
        candidateCap = run.ledger.cap,
        candidateMost = candidateMost,
    )

    private inner class ExampleAnswers(private val run: ContentReviewRun, private val row: ModelLimits) {
        private val pacer: MinutePacer = MinutePacer(row = row, clock = clock)

        fun entryOn(request: ExampleRequest): Outcome<RunEntry> {
            var retriesLeft: Int = run.retryCount
            while (true) {
                val entry: RunEntry = when (val attempted = attemptOn(request)) {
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

        private fun attemptOn(request: ExampleRequest): Outcome<RunEntry> {
            val reservation: SpendLedger.Reservation = when (val reserved = run.ledger.reserve(mostTokensOf(request))) {
                is Outcome.Failure -> return reserved
                is Outcome.Success -> reserved.value
            }
            val sendAt: Instant = when (val booked = pacer.book(request.call)) {
                is Outcome.Failure -> return booked
                is Outcome.Success -> booked.value
            }
            return answeredUnder(reservation, sendAt, request)
        }

        private fun answeredUnder(
            reservation: SpendLedger.Reservation,
            sendAt: Instant,
            request: ExampleRequest,
        ): Outcome<RunEntry> {
            wait.until(sendAt)
            val sentAt: Instant = clock.instant()
            val answer: Outcome<ModelVerdict> = model.verdictOn(request.request)
            val latency: Duration = Duration.between(sentAt, clock.instant())
            val settled: Outcome<Unit> = reservation.settle(usageOf(answer))
            val entry = RunEntry(example = request.example, answer = answer, latency = latency)
            return if (settled is Outcome.Failure) settled else Outcome.Success(entry)
        }

        private fun mostTokensOf(request: ExampleRequest): Long = row.mostOf(request.call).tokens
    }
}

private data class ExampleRequest(val example: ExampleId, val request: VerdictRequest, val call: ModelCall)

private fun requestOn(run: ContentReviewRun, example: Example): ExampleRequest {
    val prompt: String = run.prompt.render(example.row)
    return ExampleRequest(
        example = example.id,
        request = VerdictRequest(model = run.candidate, prompt = prompt, parameters = run.parameters),
        call = ModelCall(
            model = run.candidate,
            prompt = PromptBytes.of(prompt),
            maxOutputTokens = run.parameters.maxCompletionTokens,
        ),
    )
}

private fun usageOf(answer: Outcome<ModelVerdict>): RequestEnd = when (answer) {
    is Outcome.Success -> answer.value.usage
    is Outcome.Failure -> (answer.failure as? RunFailure.AnswerOffSchema)?.usage ?: RequestEnd.NoUsage
}

private sealed interface AfterAnswer {
    data class Done(val outcome: Outcome<RunEntry>) : AfterAnswer

    data class RetryAfter(val wait: Duration, val failure: RunFailure) : AfterAnswer
}

private fun afterAnswer(entry: RunEntry, run: ContentReviewRun): AfterAnswer = when (val answer = entry.answer) {
    is Outcome.Success -> AfterAnswer.Done(Outcome.Success(entry))
    is Outcome.Failure -> afterFailure(entry, answer.failure, run)
}

private fun afterFailure(entry: RunEntry, failure: RunFailure, run: ContentReviewRun): AfterAnswer {
    if (failure is RunFailure.AnswerOffSchema) return AfterAnswer.Done(Outcome.Success(entry))
    if (failure !is RunFailure.Retryable) return AfterAnswer.Done(Outcome.Failure(failure))
    val wait: Duration = waitBefore(failure, run)
    if (wait <= run.longestRetryWait) return AfterAnswer.RetryAfter(wait = wait, failure = failure)
    val pastLongest = RunFailure.RetryWaitPastLongest(failure.model, wait, run.longestRetryWait)
    return AfterAnswer.Done(Outcome.Failure(pastLongest))
}

private fun waitBefore(retryable: RunFailure.Retryable, run: ContentReviewRun): Duration = when (retryable) {
    is RunFailure.RateLimited -> retryable.retryAfter ?: run.defaultRetryWait
    is RunFailure.ModelUnreachable -> Duration.ZERO
}
