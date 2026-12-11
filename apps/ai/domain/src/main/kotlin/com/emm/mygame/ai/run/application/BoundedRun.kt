package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Recorder
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.Wait
import java.time.InstantSource

private val nothingToSend: RequestsAndTokens = RequestsAndTokens(requests = 0, tokens = 0)

internal class BoundedRun<H, E>(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val wait: Wait,
    private val vendor: Vendor,
    private val recorder: Recorder<H, E>,
    private val stoppingAnswer: StoppingAnswer,
) {
    fun <A : ModelAnswer> execute(
        ledger: SpendLedger,
        retries: RetryPolicy,
        requests: List<RunRequest<A, E>>,
        unsentEntries: List<E>,
        headerOf: (RequestsAndTokens) -> H,
        onAdmitted: (H) -> Unit,
    ): Outcome<RunEnded<H, E>> {
        if (requests.isEmpty()) {
            return recorded(headerOf(nothingToSend), onAdmitted, unsentEntries) { Outcome.Success(RunEnd.Complete) }
        }
        val plan = RunPlan(
            candidateCalls = requests.map(RunRequest<A, E>::call),
            retryCount = retries.count,
            candidateCap = ledger.cap,
        )
        val admitted: RunPlan.Admitted = when (val admission = plan.admit(limits, vendor)) {
            is Outcome.Failure -> return admission
            is Outcome.Success -> admission.value
        }
        val loop = RequestLoop(
            modelLimits = admitted.modelLimits,
            ledger = ledger,
            retries = retries,
            clock = clock,
            wait = wait,
        )
        return recorded(headerOf(admitted.most), onAdmitted, unsentEntries) { entries: MutableList<E> ->
            sentEnd(loop, requests, entries)
        }
    }

    private fun recorded(
        header: H,
        onAdmitted: (H) -> Unit,
        unsentEntries: List<E>,
        sentEndOf: (MutableList<E>) -> Outcome<RunEnd>,
    ): Outcome<RunEnded<H, E>> {
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(header, unsentEntries, sentEndOf)
    }

    private fun entriesRecorded(
        header: H,
        unsentEntries: List<E>,
        sentEndOf: (MutableList<E>) -> Outcome<RunEnd>,
    ): Outcome<RunEnded<H, E>> {
        val entries: MutableList<E> = mutableListOf()
        val recordedUnsent: Outcome<Unit> = recordedAll(unsentEntries, entries)
        if (recordedUnsent is Outcome.Failure) return recordedUnsent
        val end: RunEnd = when (val sent = sentEndOf(entries)) {
            is Outcome.Failure -> return sent
            is Outcome.Success -> sent.value
        }
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(RunEnded(header, entries, end))
    }

    private fun <A : ModelAnswer> sentEnd(
        loop: RequestLoop,
        requests: List<RunRequest<A, E>>,
        entries: MutableList<E>,
    ): Outcome<RunEnd> {
        for (request: RunRequest<A, E> in requests) {
            val step: RunStep = when (val sent = sentRecorded(loop, request, entries)) {
                is Outcome.Failure -> return sent
                is Outcome.Success -> sent.value
            }
            if (step is RunStep.Stop) return Outcome.Success(RunEnd.Stopped(step.failure))
        }
        return Outcome.Success(RunEnd.Complete)
    }

    private fun <A : ModelAnswer> sentRecorded(
        loop: RequestLoop,
        request: RunRequest<A, E>,
        entries: MutableList<E>,
    ): Outcome<RunStep> {
        val answered: TimedAnswer<A> = when (val sent = loop.answerOn(request.call, request.send)) {
            is Outcome.Failure -> return Outcome.Success(RunStep.Stop(sent.failure))
            is Outcome.Success -> sent.value
        }
        val step: RunStep = answered.step
        if (step is RunStep.Stop && stoppingAnswer == StoppingAnswer.Dropped) return Outcome.Success(step)
        val recorded: Outcome<Unit> = recordedAll(request.entriesOf(answered.answer, answered.latency), entries)
        return if (recorded is Outcome.Failure) recorded else Outcome.Success(step)
    }

    private fun recordedAll(toRecord: List<E>, entries: MutableList<E>): Outcome<Unit> {
        for (entry: E in toRecord) {
            val recorded: Outcome<Unit> = recorder.recordEntry(entry)
            if (recorded is Outcome.Failure) return recorded
            entries += entry
        }
        return Outcome.Success(Unit)
    }
}
