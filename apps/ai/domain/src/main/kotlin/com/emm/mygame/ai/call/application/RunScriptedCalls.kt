package com.emm.mygame.ai.call.application

import com.emm.mygame.ai.call.domain.CallEntry
import com.emm.mygame.ai.call.domain.CallExample
import com.emm.mygame.ai.call.domain.CallModel
import com.emm.mygame.ai.call.domain.CallRecord
import com.emm.mygame.ai.call.domain.CallRecorder
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.run.application.BoundedRun
import com.emm.mygame.ai.run.application.RunEnded
import com.emm.mygame.ai.run.application.RunRequest
import com.emm.mygame.ai.run.application.StoppingAnswer
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.Wait
import java.time.Duration
import java.time.InstantSource

class RunScriptedCalls(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: CallModel,
    private val wait: Wait,
    private val recorder: CallRecorder,
) {
    fun execute(run: ScriptedCallsRun, onAdmitted: (RunHeader) -> Unit): Outcome<CallRecord> {
        val bounded: BoundedRun<RunHeader, CallEntry> =
            BoundedRun(limits, clock, wait, model.vendor, recorder, StoppingAnswer.Dropped)
        val ended: Outcome<RunEnded<RunHeader, CallEntry>> = bounded.execute(
            ledger = run.ledger,
            retries = run.retries,
            requests = run.dataset.examples.map { example: CallExample -> requestOn(run, example) },
            unsentEntries = emptyList(),
            headerOf = { candidateMost: RequestsAndTokens -> headerOf(run, candidateMost) },
            onAdmitted = onAdmitted,
        )
        return when (ended) {
            is Outcome.Failure -> ended
            is Outcome.Success -> Outcome.Success(CallRecord(ended.value.header, ended.value.entries, ended.value.end))
        }
    }

    private fun headerOf(run: ScriptedCallsRun, candidateMost: RequestsAndTokens): RunHeader = RunHeader(
        candidate = run.candidate.model,
        prompt = run.candidate.prompt.id,
        start = clock.instant(),
        dataset = run.dataset.id,
        parameters = run.candidate.parameters,
        candidateCap = run.ledger.cap,
        candidateMost = candidateMost,
    )

    private fun requestOn(run: ScriptedCallsRun, example: CallExample): RunRequest<ModelLine, CallEntry> {
        val call: ModelCall = run.candidate.callOn(example.turn)
        return RunRequest(
            call = call,
            send = { limits: ModelLimits -> model.lineOn(run.candidate.requestOn(example.turn), limits) },
            entriesOf = { answer: Outcome<ModelLine>, latency: Duration ->
                listOf(CallEntry(example.id, call.prompt, answer, latency))
            },
        )
    }
}
