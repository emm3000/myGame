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
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestLoop
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.TimedAnswer
import com.emm.mygame.ai.run.domain.Wait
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
        val loop: RequestLoop = loopOf(run)
        val entries: MutableList<RunEntry> = mutableListOf()
        for (request: ExampleRequest in requests) {
            val entry: RunEntry = when (val answered = entryOn(request, loop)) {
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

    private fun entryOn(request: ExampleRequest, loop: RequestLoop): Outcome<RunEntry> {
        val answered: TimedAnswer<ModelVerdict> =
            when (val sent = loop.answerOn(request.call) { model.verdictOn(request.request) }) {
                is Outcome.Failure -> return sent
                is Outcome.Success -> sent.value
            }
        val stop: RunFailure? = answered.stoppingFailure
        if (stop != null) return Outcome.Failure(stop)
        return Outcome.Success(RunEntry(request.example, answered.answer, answered.latency))
    }

    private fun loopOf(run: ContentReviewRun): RequestLoop = RequestLoop(
        row = limits.models.getValue(run.candidate),
        ledger = run.ledger,
        retryCount = run.retryCount,
        defaultRetryWait = run.defaultRetryWait,
        longestRetryWait = run.longestRetryWait,
        clock = clock,
        wait = wait,
    )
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
