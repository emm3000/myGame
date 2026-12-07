package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingRunEnd
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.JudgingRecord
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

private val nothingToSend: RequestsAndTokens = RequestsAndTokens(requests = 0, tokens = 0)

class JudgeGatedDrafts(
    private val limits: LimitTable,
    private val clock: InstantSource,
    private val model: VerdictModel,
    private val wait: Wait,
    private val recorder: JudgeRecorder,
) {
    fun execute(run: JudgingRun, onAdmitted: (JudgeHeader) -> Unit): Outcome<JudgingRecord> {
        val passed: List<GatedDraft.Passed> = run.gatedDrafts.filterIsInstance<GatedDraft.Passed>()
        val before: Map<FrameKey, JudgedBefore> = run.judgedBefore.associateBy(JudgedBefore::frame)
        val skipped: List<JudgedBefore> =
            passed.map { gated -> gated.draft.frameKey }.distinct().mapNotNull(before::get)
        val requests: List<RowRequest> = passed.filter { gated -> gated.draft.frameKey !in before }
            .groupBy { gated -> gated.draft.frameKey }.values
            .map { sharing: List<GatedDraft.Passed> -> requestOn(run, sharing) }
        val judgeMost: RequestsAndTokens = when (val admitted = admitted(run, requests)) {
            is Outcome.Failure -> return admitted
            is Outcome.Success -> admitted.value
        }
        val header: JudgeHeader = headerOf(run, judgeMost, skipped)
        onAdmitted(header)
        val recordedHeader: Outcome<Unit> = recorder.recordHeader(header)
        if (recordedHeader is Outcome.Failure) return recordedHeader
        return entriesRecorded(run, requests)
    }

    private fun admitted(run: JudgingRun, requests: List<RowRequest>): Outcome<RequestsAndTokens> {
        if (requests.isEmpty()) return Outcome.Success(nothingToSend)
        val plan = RunPlan(
            candidateCalls = requests.map(RowRequest::call),
            retryCount = run.retryCount,
            candidateCap = run.ledger.cap,
        )
        return plan.admit(limits, model.vendor)
    }

    private fun entriesRecorded(run: JudgingRun, requests: List<RowRequest>): Outcome<JudgingRecord> {
        val entries: MutableList<JudgeEntry> = mutableListOf()
        val gateFailed: List<JudgeEntry> = run.gatedDrafts.filterIsInstance<GatedDraft.Failed>()
            .map { failed: GatedDraft.Failed -> JudgeEntry.GateFailed(failed.draft, failed.failures) }
        val recordedGate: Outcome<Unit> = recordedAll(gateFailed, entries)
        if (recordedGate is Outcome.Failure) return recordedGate
        val end: DraftingRunEnd = when (val judged = judgedEnd(run, requests, entries)) {
            is Outcome.Failure -> return judged
            is Outcome.Success -> judged.value
        }
        return ended(JudgingRecord(entries, end))
    }

    private fun judgedEnd(
        run: JudgingRun,
        requests: List<RowRequest>,
        entries: MutableList<JudgeEntry>,
    ): Outcome<DraftingRunEnd> {
        val loop: RequestLoop by lazy { loopOf(run) }
        for (request: RowRequest in requests) {
            val stop: RunFailure? = when (val judged = judgedRecorded(loop, request, entries)) {
                is Outcome.Failure -> return judged
                is Outcome.Success -> judged.value
            }
            if (stop != null) return Outcome.Success(DraftingRunEnd.Stopped(stop))
        }
        return Outcome.Success(DraftingRunEnd.Complete)
    }

    private fun judgedRecorded(
        loop: RequestLoop,
        request: RowRequest,
        entries: MutableList<JudgeEntry>,
    ): Outcome<RunFailure?> {
        val answered: TimedAnswer<ModelVerdict> =
            when (val sent = loop.answerOn(request.call) { model.verdictOn(request.request) }) {
                is Outcome.Failure -> return Outcome.Success(sent.failure)
                is Outcome.Success -> sent.value
            }
        val judged: List<JudgeEntry> =
            request.drafts.map { draft: Draft -> JudgeEntry.Judged(draft, answered.answer, answered.latency) }
        val recorded: Outcome<Unit> = recordedAll(judged, entries)
        return if (recorded is Outcome.Failure) recorded else Outcome.Success(answered.stoppingFailure)
    }

    private fun recordedAll(toRecord: List<JudgeEntry>, entries: MutableList<JudgeEntry>): Outcome<Unit> {
        for (entry: JudgeEntry in toRecord) {
            val recorded: Outcome<Unit> = recorder.recordEntry(entry)
            if (recorded is Outcome.Failure) return recorded
            entries += entry
        }
        return Outcome.Success(Unit)
    }

    private fun ended(record: JudgingRecord): Outcome<JudgingRecord> {
        val recordedEnd: Outcome<Unit> = recorder.recordEnd(record.end)
        return if (recordedEnd is Outcome.Failure) recordedEnd else Outcome.Success(record)
    }

    private fun headerOf(run: JudgingRun, judgeMost: RequestsAndTokens, skipped: List<JudgedBefore>): JudgeHeader =
        JudgeHeader(
            judge = run.judge,
            prompt = run.prompt.id,
            start = clock.instant(),
            parameters = run.parameters,
            judgeCap = run.ledger.cap,
            judgeMost = judgeMost,
            skipped = skipped,
        )

    private fun loopOf(run: JudgingRun): RequestLoop = RequestLoop(
        row = limits.models.getValue(run.judge),
        ledger = run.ledger,
        retryCount = run.retryCount,
        defaultRetryWait = run.defaultRetryWait,
        longestRetryWait = run.longestRetryWait,
        clock = clock,
        wait = wait,
    )
}

private data class RowRequest(val drafts: List<Draft>, val request: VerdictRequest, val call: ModelCall)

private fun requestOn(run: JudgingRun, sharing: List<GatedDraft.Passed>): RowRequest {
    val prompt: String = run.prompt.render(sharing.first().row)
    return RowRequest(
        drafts = sharing.map(GatedDraft.Passed::draft),
        request = VerdictRequest(model = run.judge, prompt = prompt, parameters = run.parameters),
        call = ModelCall(
            model = run.judge,
            prompt = PromptBytes.of(prompt),
            maxOutputTokens = run.parameters.maxCompletionTokens,
        ),
    )
}
