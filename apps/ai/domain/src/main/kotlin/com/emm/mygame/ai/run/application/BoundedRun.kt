package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.Recorder
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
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
        val most: RequestsAndTokens = when (val admitted = admitted(ledger, retries, requests)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val header: H = headerOf(most)
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(header, ledger, retries, requests, unsentEntries)
    }

    private fun <A : ModelAnswer> entriesRecorded(
        header: H,
        ledger: SpendLedger,
        retries: RetryPolicy,
        requests: List<RunRequest<A, E>>,
        unsentEntries: List<E>,
    ): Outcome<RunEnded<H, E>> {
        val entries: MutableList<E> = mutableListOf()
        val recordedUnsent: Outcome<Unit> = recordedAll(unsentEntries, entries)
        if (recordedUnsent is Outcome.Failure) return recordedUnsent
        val end: RunEnd = when (val sent = sentEnd(ledger, retries, requests, entries)) {
            is Outcome.Failure -> return sent
            is Outcome.Success -> sent.value
        }
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(RunEnded(header, entries, end))
    }

    private fun admitted(
        ledger: SpendLedger,
        retries: RetryPolicy,
        requests: List<RunRequest<*, E>>,
    ): Outcome<RequestsAndTokens> {
        if (requests.isEmpty()) return Outcome.Success(nothingToSend)
        val plan = RunPlan(
            candidateCalls = requests.map(RunRequest<*, E>::call),
            retryCount = retries.count,
            candidateCap = ledger.cap,
        )
        return plan.admit(limits, vendor)
    }

    private fun <A : ModelAnswer> sentEnd(
        ledger: SpendLedger,
        retries: RetryPolicy,
        requests: List<RunRequest<A, E>>,
        entries: MutableList<E>,
    ): Outcome<RunEnd> {
        if (requests.isEmpty()) return Outcome.Success(RunEnd.Complete)
        val loop = RequestLoop(
            row = limits.models.getValue(requests.first().call.model),
            ledger = ledger,
            retries = retries,
            clock = clock,
            wait = wait,
        )
        for (request: RunRequest<A, E> in requests) {
            val stop: RunFailure? = when (val sent = sentRecorded(loop, request, entries)) {
                is Outcome.Failure -> return sent
                is Outcome.Success -> sent.value
            }
            if (stop != null) return Outcome.Success(RunEnd.Stopped(stop))
        }
        return Outcome.Success(RunEnd.Complete)
    }

    private fun <A : ModelAnswer> sentRecorded(
        loop: RequestLoop,
        request: RunRequest<A, E>,
        entries: MutableList<E>,
    ): Outcome<RunFailure?> {
        val answered: TimedAnswer<A> = when (val sent = loop.answerOn(request.call, request.send)) {
            is Outcome.Failure -> return Outcome.Success(sent.failure)
            is Outcome.Success -> sent.value
        }
        val stop: RunFailure? = answered.stoppingFailure
        if (stop != null && stoppingAnswer == StoppingAnswer.Dropped) return Outcome.Success(stop)
        val recorded: Outcome<Unit> = recordedAll(request.entriesOf(answered.answer, answered.latency), entries)
        return if (recorded is Outcome.Failure) recorded else Outcome.Success(stop)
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
