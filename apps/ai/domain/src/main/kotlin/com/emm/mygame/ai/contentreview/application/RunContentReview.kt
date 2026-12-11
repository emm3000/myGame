package com.emm.mygame.ai.contentreview.application

import com.emm.mygame.ai.contentreview.domain.Example
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.ReviewEntry
import com.emm.mygame.ai.contentreview.domain.ReviewRecord
import com.emm.mygame.ai.contentreview.domain.ReviewRecorder
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.application.BoundedRun
import com.emm.mygame.ai.run.application.RunEnded
import com.emm.mygame.ai.run.application.RunRequest
import com.emm.mygame.ai.run.application.StoppingAnswer
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptBytes
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.InstantSource

class RunContentReview(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: VerdictModel,
    private val wait: Wait,
    private val recorder: ReviewRecorder,
) {
    fun execute(run: ContentReviewRun, onAdmitted: (RunHeader) -> Unit): Outcome<ReviewRecord> {
        val bounded: BoundedRun<RunHeader, ReviewEntry> =
            BoundedRun(limits, clock, wait, model.vendor, recorder, StoppingAnswer.Dropped)
        val ended: Outcome<RunEnded<RunHeader, ReviewEntry>> = bounded.execute(
            ledger = run.ledger,
            retries = run.retries,
            requests = run.dataset.examples.map { example: Example -> requestOn(run, example) },
            unsentEntries = emptyList(),
            headerOf = { candidateMost: RequestsAndTokens -> headerOf(run, candidateMost) },
            onAdmitted = onAdmitted,
        )
        return when (ended) {
            is Outcome.Failure -> ended
            is Outcome.Success ->
                Outcome.Success(ReviewRecord(ended.value.header, ended.value.entries, ended.value.end))
        }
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

    private fun requestOn(run: ContentReviewRun, example: Example): RunRequest<ModelVerdict, ReviewEntry> {
        val prompt: String = run.prompt.render(example.row)
        val verdictRequest = VerdictRequest(model = run.candidate, prompt = prompt, parameters = run.parameters)
        return RunRequest(
            call = ModelCall(
                model = run.candidate,
                prompt = PromptBytes.of(prompt),
                maxOutputTokens = run.parameters.maxCompletionTokens,
            ),
            send = { limits: ModelLimits -> model.verdictOn(verdictRequest, limits) },
            entriesOf = { answer: Outcome<ModelVerdict>, latency: Duration ->
                listOf(ReviewEntry(example.id, answer, latency))
            },
        )
    }
}
